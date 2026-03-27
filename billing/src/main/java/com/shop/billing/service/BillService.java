package com.shop.billing.service;

import com.shop.billing.dto.request.BillItemRequest;
import com.shop.billing.dto.request.BillRequest;
import com.shop.billing.dto.request.CancelBillRequest;
import com.shop.billing.dto.response.BillItemResponse;
import com.shop.billing.dto.response.BillResponse;
import com.shop.billing.entity.*;
import com.shop.billing.enums.BillStatus;
import com.shop.billing.enums.PaymentMode;
import com.shop.billing.exception.BusinessException;
import com.shop.billing.exception.ResourceNotFoundException;
import com.shop.billing.repository.BillRepository;
import com.shop.billing.repository.CustomerRepository;
import com.shop.billing.repository.PaymentRepository;
import com.shop.billing.repository.ProductRepository;
import com.shop.billing.util.InvoiceNumberUtil;
import com.shop.billing.service.RoleGuard;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BillService {

    private final BillRepository      billRepository;
    private final PaymentRepository   paymentRepository;
    private final ProductRepository   productRepository;
    private final CustomerRepository  customerRepository;
    private final ShopService         shopService;
    private final CustomerService     customerService;
    private final UserService         userService;
    private final InvoiceNumberUtil   invoiceNumberUtil;
    private final RoleGuard           roleGuard;
    private final AuditLogService     auditLogService;

    @Transactional
    public BillResponse createBill(BillRequest request) {
        log.info("createBill: shopId={} createdBy={}", request.getShopId(), request.getCreatedByUserId());
        Shop shop      = shopService.findById(request.getShopId());
        User createdBy = roleGuard.requireActiveUser(request.getCreatedByUserId());

        Customer customer = null;
        if (request.getCustomerId() != null) {
            customer = customerService.findById(request.getCustomerId());
        }

        // ── Fix 2.1: Race-condition-safe invoice number ─────────────────────
        // InvoiceNumberUtil uses PESSIMISTIC_WRITE lock on invoice_sequences row.
        // Concurrent requests block here until the first one commits.
        String invoiceNumber;
        if (request.isManualEntry() && request.getManualInvoiceNumber() != null) {
            if (billRepository.findByInvoiceNumber(request.getManualInvoiceNumber()).isPresent()) {
                throw new BusinessException("Invoice number already exists: "
                        + request.getManualInvoiceNumber());
            }
            invoiceNumber = request.getManualInvoiceNumber();
        } else {
            invoiceNumber = invoiceNumberUtil.nextInvoiceNumber(shop.getId());
        }

        // ── Fix 2.2: Validate + lock product rows before deducting stock ────
        List<BillItem> billItems = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        for (BillItemRequest itemReq : request.getItems()) {

            // PESSIMISTIC_WRITE — only one transaction can deduct this product at a time
            Product product = productRepository.findByIdForUpdate(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product not found with id: " + itemReq.getProductId()));

            if (!product.isActive()) {
                throw new BusinessException("Product is no longer active: " + product.getName());
            }

            // 2.4 — active check already enforced via findByIdForUpdate + isActive guard
            if (!product.getShop().getId().equals(shop.getId())) {
                throw new BusinessException(
                        "Product " + product.getName() + " does not belong to this shop");
            }

            if (product.getStockQuantity().compareTo(itemReq.getQuantity()) < 0) {
                throw new BusinessException(
                        "Insufficient stock for: " + product.getName()
                        + ". Available: " + product.getStockQuantity()
                        + " " + product.getUnit());
            }

            BigDecimal itemTotal = product.getPrice()
                    .multiply(itemReq.getQuantity())
                    .setScale(2, RoundingMode.HALF_UP);

            BillItem billItem = BillItem.builder()
                    .product(product)
                    .productName(product.getName())
                    .quantity(itemReq.getQuantity())
                    .unitPrice(product.getPrice())
                    .totalPrice(itemTotal)
                    .build();

            billItems.add(billItem);
            subtotal = subtotal.add(itemTotal);

            // Deduct stock — safe because we hold the row lock
            product.setStockQuantity(
                    product.getStockQuantity().subtract(itemReq.getQuantity()));
            productRepository.save(product);
        }

        // ── Calculate discount & total ───────────────────────────────────────
        BigDecimal discountPercent = request.getDiscountPercent() != null
                ? request.getDiscountPercent() : BigDecimal.ZERO;
        BigDecimal discountAmount  = subtotal
                .multiply(discountPercent)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.subtract(discountAmount);

        // ── Validate payment ─────────────────────────────────────────────────
        BigDecimal paidAmount = request.getPaidAmount() != null
                ? request.getPaidAmount() : BigDecimal.ZERO;

        if (paidAmount.compareTo(totalAmount) > 0) {
            throw new BusinessException(
                    "Paid amount (" + paidAmount + ") cannot exceed total amount (" + totalAmount + ")");
        }

        BigDecimal balanceAmount = totalAmount.subtract(paidAmount);

        // ── Determine status ─────────────────────────────────────────────────
        BillStatus status;
        if (paidAmount.compareTo(totalAmount) >= 0) {
            status = BillStatus.PAID;
        } else if (paidAmount.compareTo(BigDecimal.ZERO) > 0) {
            status = BillStatus.PARTIAL;
        } else {
            status = BillStatus.CREDIT;
        }

        // ── Build & save bill ────────────────────────────────────────────────
        // 3.2 Bill is immutable after creation — no edit endpoint exists.
        // Only cancel() and recordPayment() are allowed post-creation.
        Bill bill = Bill.builder()
                .invoiceNumber(invoiceNumber)
                .shop(shop)
                .customer(customer)
                .createdBy(createdBy)
                .subtotal(subtotal)
                .discountPercent(discountPercent)
                .discountAmount(discountAmount)
                .totalAmount(totalAmount)
                .paidAmount(paidAmount)
                .balanceAmount(balanceAmount)
                .status(status)
                .manualEntry(request.isManualEntry())
                .build();

        bill = billRepository.save(bill);

        for (BillItem item : billItems) {
            item.setBill(bill);
        }
        bill.setItems(billItems);
        bill = billRepository.save(bill);

        // ── Record initial payment ───────────────────────────────────────────
        if (paidAmount.compareTo(BigDecimal.ZERO) > 0 && customer != null) {
            PaymentMode mode = request.getPaymentMode() != null
                    ? request.getPaymentMode() : PaymentMode.CASH;
            Payment payment = Payment.builder()
                    .bill(bill)
                    .customer(customer)
                    .shop(shop)
                    .amount(paidAmount)
                    .paymentMode(mode)
                    .notes("Payment at billing")
                    .build();
            paymentRepository.save(payment);
        }

        // ── Update customer credit ───────────────────────────────────────────
        if (customer != null && balanceAmount.compareTo(BigDecimal.ZERO) > 0) {
            customer.setOutstandingCredit(
                    customer.getOutstandingCredit().add(balanceAmount));
            customerRepository.save(customer);
        }

        BillResponse billResp = toResponse(bill);
        auditLogService.log("BILL_CREATE",
                "Bill created: " + billResp.getInvoiceNumber()
                        + " amount=₹" + billResp.getTotalAmount()
                        + (customer != null ? " customer=" + customer.getName() : " (Walk-in)"),
                request.getCreatedByUserId(), null,
                shop.getId(), "BILL", bill.getId(), "system");
        return billResp;
    }

    // ── 3.2: Bill Lock — no edit endpoint. Only these three operations allowed ──

    public BillResponse getBillById(Long id) {
        log.debug("getBillById: id={}", id);
        return toResponse(findById(id));
    }

    public BillResponse getBillByInvoiceNumber(String invoiceNumber) {
        log.debug("getBillByInvoiceNumber: invoice={}", invoiceNumber);
        Bill bill = billRepository.findByInvoiceNumber(invoiceNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Bill not found with invoice: " + invoiceNumber));
        return toResponse(bill);
    }

    public List<BillResponse> getBillsByShop(Long shopId) {
        log.debug("getBillsByShop: shopId={}", shopId);
        shopService.findById(shopId);
        return billRepository.findByShopIdOrderByCreatedAtDesc(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<BillResponse> getBillsByCustomer(Long shopId, Long customerId) {
        return billRepository.findByShopIdAndCustomerIdOrderByCreatedAtDesc(shopId, customerId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<BillResponse> getBillsByDateRange(Long shopId, LocalDate from, LocalDate to) {
        LocalDateTime fromDt = from.atStartOfDay();
        LocalDateTime toDt   = to.atTime(LocalTime.MAX);
        return billRepository.findByShopIdAndDateRange(shopId, fromDt, toDt)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    public BillResponse cancelBill(Long id, CancelBillRequest request) {
        log.info("cancelBill: billId={} requestedBy={}", id, request.getRequestedByUserId());
        // Only ADMIN can cancel bills
        roleGuard.requireAdmin(request.getRequestedByUserId());

        Bill bill = findById(id);

        if (bill.getStatus() == BillStatus.CANCELLED) {
            throw new BusinessException("Bill is already cancelled");
        }

        // Restore stock with row lock
        for (BillItem item : bill.getItems()) {
            Product product = productRepository.findByIdForUpdate(item.getProduct().getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product not found: " + item.getProduct().getId()));
            product.setStockQuantity(
                    product.getStockQuantity().add(item.getQuantity()));
            productRepository.save(product);
        }

        // Reverse customer credit
        if (bill.getCustomer() != null && bill.getBalanceAmount().compareTo(BigDecimal.ZERO) > 0) {
            Customer customer = bill.getCustomer();
            BigDecimal newCredit = customer.getOutstandingCredit()
                    .subtract(bill.getBalanceAmount())
                    .max(BigDecimal.ZERO);
            customer.setOutstandingCredit(newCredit);
            customerRepository.save(customer);
        }

        bill.setStatus(BillStatus.CANCELLED);
        bill.setCancelReason(request.getReason());
        BillResponse result = toResponse(billRepository.save(bill));
        // Audit
        User actor = roleGuard.requireAdmin(request.getRequestedByUserId());
        auditLogService.logFromUser("BILL_CANCEL",
                "Bill #" + bill.getInvoiceNumber() + " cancelled. Reason: " + request.getReason(),
                actor, "BILL", bill.getId(), "system");
        return result;
    }

    public Bill findById(Long id) {
        return billRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Bill not found with id: " + id));
    }

    private BillResponse toResponse(Bill bill) {
        List<BillItemResponse> itemResponses = bill.getItems().stream()
                .map(item -> BillItemResponse.builder()
                        .id(item.getId())
                        .productId(item.getProduct().getId())
                        .productName(item.getProductName())
                        .quantity(item.getQuantity())
                        .unit(item.getProduct().getUnit().name())
                        .unitPrice(item.getUnitPrice())
                        .totalPrice(item.getTotalPrice())
                        .build())
                .collect(Collectors.toList());

        return BillResponse.builder()
                .id(bill.getId())
                .invoiceNumber(bill.getInvoiceNumber())
                .shopId(bill.getShop().getId())
                .shopName(bill.getShop().getName())
                .customerId(bill.getCustomer() != null ? bill.getCustomer().getId() : null)
                .customerName(bill.getCustomer() != null ? bill.getCustomer().getName() : null)
                .customerPhone(bill.getCustomer() != null ? bill.getCustomer().getPhone() : null)
                .createdByName(bill.getCreatedBy().getName())
                .items(itemResponses)
                .subtotal(bill.getSubtotal())
                .discountPercent(bill.getDiscountPercent())
                .discountAmount(bill.getDiscountAmount())
                .totalAmount(bill.getTotalAmount())
                .paidAmount(bill.getPaidAmount())
                .balanceAmount(bill.getBalanceAmount())
                .status(bill.getStatus())
                .manualEntry(bill.isManualEntry())
                .cancelReason(bill.getCancelReason())
                .createdAt(bill.getCreatedAt())
                .build();
    }
}
