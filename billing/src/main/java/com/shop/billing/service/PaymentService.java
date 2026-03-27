package com.shop.billing.service;

import com.shop.billing.dto.request.PaymentRequest;
import com.shop.billing.dto.response.PaymentResponse;
import com.shop.billing.entity.Bill;
import com.shop.billing.entity.Customer;
import com.shop.billing.entity.Payment;
import com.shop.billing.entity.Shop;
import com.shop.billing.enums.BillStatus;
import com.shop.billing.exception.BusinessException;
import com.shop.billing.repository.BillRepository;
import com.shop.billing.repository.CustomerRepository;
import com.shop.billing.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository  paymentRepository;
    private final BillRepository     billRepository;
    private final CustomerRepository customerRepository;
    private final CustomerService    customerService;
    private final ShopService        shopService;
    private final BillService        billService;
    private final AuditLogService   auditLogService;

    @Transactional
    public PaymentResponse recordPayment(PaymentRequest request) {
        log.info("recordPayment: shopId={} customerId={} amount={}", request.getShopId(), request.getCustomerId(), request.getAmount());
        Shop     shop     = shopService.findById(request.getShopId());
        Customer customer = customerService.findById(request.getCustomerId());

        // ── Fix 2.3: Over-collection protection ─────────────────────────────
        // Guard 1: payment must not exceed customer's total outstanding credit
        if (request.getAmount().compareTo(customer.getOutstandingCredit()) > 0) {
            throw new BusinessException(
                    "Payment amount (" + request.getAmount()
                    + ") exceeds customer outstanding credit ("
                    + customer.getOutstandingCredit() + ")");
        }

        Bill bill = null;
        if (request.getBillId() != null) {
            bill = billService.findById(request.getBillId());

            // Guard 2: bill-level checks
            if (bill.getStatus() == BillStatus.CANCELLED) {
                throw new BusinessException("Cannot record payment for a cancelled bill");
            }
            if (bill.getStatus() == BillStatus.PAID) {
                throw new BusinessException("Bill is already fully paid");
            }

            // Guard 3: payment must not exceed this bill's balance
            if (request.getAmount().compareTo(bill.getBalanceAmount()) > 0) {
                throw new BusinessException(
                        "Payment amount (" + request.getAmount()
                        + ") exceeds bill balance (" + bill.getBalanceAmount() + ")");
            }

            // Update bill
            BigDecimal newPaid    = bill.getPaidAmount().add(request.getAmount());
            BigDecimal newBalance = bill.getTotalAmount().subtract(newPaid).max(BigDecimal.ZERO);
            bill.setPaidAmount(newPaid);
            bill.setBalanceAmount(newBalance);
            bill.setStatus(newBalance.compareTo(BigDecimal.ZERO) <= 0
                    ? BillStatus.PAID : BillStatus.PARTIAL);
            billRepository.save(bill);
        }

        // Reduce customer outstanding credit — max(0) guards against floating point edge cases
        BigDecimal newCredit = customer.getOutstandingCredit()
                .subtract(request.getAmount())
                .max(BigDecimal.ZERO);
        customer.setOutstandingCredit(newCredit);
        customerRepository.save(customer);

        Payment payment = Payment.builder()
                .bill(bill)
                .customer(customer)
                .shop(shop)
                .amount(request.getAmount())
                .paymentMode(request.getPaymentMode())
                .notes(request.getNotes())
                .build();

        PaymentResponse resp = toResponse(paymentRepository.save(payment));
        auditLogService.log("PAYMENT_RECORD",
                "Payment recorded: " + resp.getAmount() + " from customer=" + request.getCustomerId(),
                request.getCreatedByUserId(), null, request.getShopId(), "PAYMENT", resp.getId(), "system");
        return resp;
    }

    public List<PaymentResponse> getPaymentsByCustomer(Long customerId) {
        customerService.findById(customerId);
        return paymentRepository.findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<PaymentResponse> getPaymentsByBill(Long billId) {
        return paymentRepository.findByBillIdOrderByCreatedAtDesc(billId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<PaymentResponse> getPaymentsByShop(Long shopId) {
        shopService.findById(shopId);
        return paymentRepository.findByShopIdOrderByCreatedAtDesc(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    private PaymentResponse toResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .billId(payment.getBill() != null ? payment.getBill().getId() : null)
                .invoiceNumber(payment.getBill() != null ? payment.getBill().getInvoiceNumber() : null)
                .customerId(payment.getCustomer().getId())
                .customerName(payment.getCustomer().getName())
                .amount(payment.getAmount())
                .paymentMode(payment.getPaymentMode())
                .notes(payment.getNotes())
                .createdAt(payment.getCreatedAt())
                .build();
    }
}
