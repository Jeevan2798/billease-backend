package com.shop.billing.service;

import com.shop.billing.dto.request.*;
import com.shop.billing.dto.response.*;
import com.shop.billing.entity.*;
import com.shop.billing.enums.*;
import com.shop.billing.exception.*;
import com.shop.billing.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierPurchaseService {

    private final SupplierPurchaseRepository purchaseRepository;
    private final SupplierPaymentRepository  paymentRepository;
    private final SupplierRepository         supplierRepository;
    private final ProductRepository          productRepository;
    private final ShopService                shopService;
    private final RoleGuard                  roleGuard;

    @Transactional
    public SupplierPurchaseResponse recordPurchase(SupplierPurchaseRequest req) {
        User requester = roleGuard.requireAdmin(req.getRequestedByUserId());
        Shop shop      = shopService.findById(req.getShopId());
        roleGuard.requireSameShop(requester, shop.getId());

        Supplier supplier = supplierRepository.findById(req.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));

        BigDecimal paid    = req.getPaidAmount()    != null ? req.getPaidAmount()    : BigDecimal.ZERO;
        BigDecimal total   = req.getTotalAmount();
        BigDecimal balance = total.subtract(paid);

        SupplierPurchaseStatus status;
        if (balance.compareTo(BigDecimal.ZERO) <= 0)       status = SupplierPurchaseStatus.PAID;
        else if (paid.compareTo(BigDecimal.ZERO) > 0)      status = SupplierPurchaseStatus.PARTIAL;
        else                                                status = SupplierPurchaseStatus.UNPAID;

        SupplierPurchase purchase = SupplierPurchase.builder()
                .supplier(supplier).shop(shop)
                .description(req.getDescription())
                .totalAmount(total).paidAmount(paid).balanceAmount(balance)
                .status(status).paymentMode(req.getPaymentMode())
                .purchaseDate(req.getPurchaseDate() != null ? req.getPurchaseDate() : LocalDate.now())
                .invoiceNumber(req.getInvoiceNumber()).notes(req.getNotes())
                .createdBy(requester).items(new ArrayList<>()).build();

        // Build line items
        if (req.getItems() != null) {
            for (SupplierPurchaseItemRequest ir : req.getItems()) {
                Product product = ir.getProductId() != null
                        ? productRepository.findById(ir.getProductId()).orElse(null) : null;
                BigDecimal lineTotal = ir.getUnitPrice().multiply(ir.getQuantity());
                SupplierPurchaseItem item = SupplierPurchaseItem.builder()
                        .supplierPurchase(purchase).product(product)
                        .itemName(product != null ? product.getName() : ir.getItemName())
                        .quantity(ir.getQuantity()).unit(ir.getUnit())
                        .unitPrice(ir.getUnitPrice()).totalPrice(lineTotal).build();
                purchase.getItems().add(item);
            }
        }

        purchase = purchaseRepository.save(purchase);

        // Update supplier outstanding balance
        if (balance.compareTo(BigDecimal.ZERO) > 0) {
            supplier.setOutstandingBalance(supplier.getOutstandingBalance().add(balance));
            supplierRepository.save(supplier);
        }

        return toResponse(purchase);
    }

    @Transactional
    public SupplierPaymentResponse recordPayment(SupplierPaymentRequest req) {
        User requester = roleGuard.requireAdmin(req.getRequestedByUserId());
        Shop shop = shopService.findById(req.getShopId());
        roleGuard.requireSameShop(requester, shop.getId());

        Supplier supplier = supplierRepository.findById(req.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found"));

        if (req.getAmount().compareTo(BigDecimal.ZERO) <= 0)
            throw new BusinessException("Payment amount must be greater than zero");

        SupplierPurchase purchase = null;
        if (req.getSupplierPurchaseId() != null) {
            purchase = purchaseRepository.findById(req.getSupplierPurchaseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier purchase not found"));
            if (req.getAmount().compareTo(purchase.getBalanceAmount()) > 0)
                throw new BusinessException("Payment amount exceeds balance due: " + purchase.getBalanceAmount());
            // Update purchase
            purchase.setPaidAmount(purchase.getPaidAmount().add(req.getAmount()));
            purchase.setBalanceAmount(purchase.getBalanceAmount().subtract(req.getAmount()));
            purchase.setStatus(purchase.getBalanceAmount().compareTo(BigDecimal.ZERO) <= 0
                    ? SupplierPurchaseStatus.PAID : SupplierPurchaseStatus.PARTIAL);
            purchaseRepository.save(purchase);
        }

        // Reduce supplier outstanding
        supplier.setOutstandingBalance(
                supplier.getOutstandingBalance().subtract(req.getAmount()).max(BigDecimal.ZERO));
        supplierRepository.save(supplier);

        SupplierPayment payment = SupplierPayment.builder()
                .supplier(supplier).supplierPurchase(purchase).shop(shop)
                .amount(req.getAmount()).paymentMode(req.getPaymentMode())
                .notes(req.getNotes()).createdBy(requester).build();

        return toPaymentResponse(paymentRepository.save(payment));
    }

    public List<SupplierPurchaseResponse> getByShop(Long shopId) {
        return purchaseRepository.findByShopIdOrderByCreatedAtDesc(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<SupplierPurchaseResponse> getBySupplier(Long supplierId) {
        return purchaseRepository.findBySupplierIdOrderByCreatedAtDesc(supplierId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<SupplierPaymentResponse> getPaymentsBySupplier(Long supplierId) {
        return paymentRepository.findBySupplierIdOrderByCreatedAtDesc(supplierId)
                .stream().map(this::toPaymentResponse).collect(Collectors.toList());
    }

    public SupplierPurchaseResponse getById(Long id) {
        return toResponse(purchaseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier purchase not found: " + id)));
    }

    SupplierPurchaseResponse toResponse(SupplierPurchase p) {
        List<SupplierPurchaseItemResponse> items = p.getItems().stream().map(i ->
                SupplierPurchaseItemResponse.builder()
                        .id(i.getId()).productId(i.getProduct() != null ? i.getProduct().getId() : null)
                        .itemName(i.getItemName()).quantity(i.getQuantity()).unit(i.getUnit())
                        .unitPrice(i.getUnitPrice()).totalPrice(i.getTotalPrice()).build()
        ).collect(Collectors.toList());

        return SupplierPurchaseResponse.builder()
                .id(p.getId()).supplierId(p.getSupplier().getId()).supplierName(p.getSupplier().getName())
                .shopId(p.getShop().getId()).description(p.getDescription()).items(items)
                .totalAmount(p.getTotalAmount()).paidAmount(p.getPaidAmount()).balanceAmount(p.getBalanceAmount())
                .status(p.getStatus()).paymentMode(p.getPaymentMode())
                .purchaseDate(p.getPurchaseDate()).invoiceNumber(p.getInvoiceNumber()).notes(p.getNotes())
                .createdByName(p.getCreatedBy() != null ? p.getCreatedBy().getName() : null)
                .createdAt(p.getCreatedAt()).build();
    }

    SupplierPaymentResponse toPaymentResponse(SupplierPayment p) {
        return SupplierPaymentResponse.builder()
                .id(p.getId()).supplierId(p.getSupplier().getId()).supplierName(p.getSupplier().getName())
                .supplierPurchaseId(p.getSupplierPurchase() != null ? p.getSupplierPurchase().getId() : null)
                .amount(p.getAmount()).paymentMode(p.getPaymentMode()).notes(p.getNotes())
                .createdByName(p.getCreatedBy() != null ? p.getCreatedBy().getName() : null)
                .createdAt(p.getCreatedAt()).build();
    }
}
