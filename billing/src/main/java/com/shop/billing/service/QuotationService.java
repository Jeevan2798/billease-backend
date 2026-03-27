package com.shop.billing.service;

import com.shop.billing.dto.request.*;
import com.shop.billing.dto.response.*;
import com.shop.billing.entity.*;
import com.shop.billing.enums.QuotationStatus;
import com.shop.billing.exception.*;
import com.shop.billing.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class QuotationService {

    private final QuotationRepository quotationRepository;
    private final ProductRepository   productRepository;
    private final CustomerRepository  customerRepository;
    private final BillService         billService;
    private final ShopService         shopService;
    private final UserService         userService;
    private final RoleGuard           roleGuard;
    private final AuditLogService      auditLogService;

    @Transactional
    public QuotationResponse createQuotation(QuotationRequest req) {
        User requester = roleGuard.requireActiveUser(req.getRequestedByUserId());
        Shop shop      = shopService.findById(req.getShopId());
        roleGuard.requireSameShop(requester, shop.getId());

        Customer customer = null;
        String   custName  = req.getCustomerName();
        String   custPhone = req.getCustomerPhone();
        if (req.getCustomerId() != null) {
            customer  = customerRepository.findById(req.getCustomerId()).orElse(null);
            if (customer != null) { custName = customer.getName(); custPhone = customer.getPhone(); }
        }

        Quotation q = Quotation.builder()
                .quotationNumber(generateQuotationNumber(req.getShopId()))
                .shop(shop).customer(customer)
                .customerName(custName).customerPhone(custPhone)
                .discountPercent(req.getDiscountPercent() != null ? req.getDiscountPercent() : BigDecimal.ZERO)
                .validUntil(req.getValidUntil()).notes(req.getNotes())
                .termsAndConditions(req.getTermsAndConditions())
                .status(QuotationStatus.DRAFT).createdBy(requester)
                .items(new ArrayList<>()).build();

        BigDecimal subtotal = BigDecimal.ZERO;
        for (QuotationItemRequest ir : req.getItems()) {
            Product product = ir.getProductId() != null
                    ? productRepository.findById(ir.getProductId()).orElse(null) : null;
            BigDecimal lineTotal = ir.getUnitPrice().multiply(ir.getQuantity());
            subtotal = subtotal.add(lineTotal);
            QuotationItem item = QuotationItem.builder()
                    .quotation(q).product(product)
                    .productName(product != null ? product.getName() : ir.getProductName())
                    .quantity(ir.getQuantity()).unit(ir.getUnit())
                    .unitPrice(ir.getUnitPrice()).totalPrice(lineTotal).build();
            q.getItems().add(item);
        }

        BigDecimal discAmt = subtotal.multiply(
                q.getDiscountPercent().divide(BigDecimal.valueOf(100)));
        q.setSubtotal(subtotal);
        q.setDiscountAmount(discAmt);
        q.setTotalAmount(subtotal.subtract(discAmt));

        QuotationResponse qResp = toResponse(quotationRepository.save(q));
        auditLogService.log("QUOTATION_CREATE",
                "Quotation created: " + qResp.getQuotationNumber()
                        + " amount=₹" + qResp.getTotalAmount(),
                req.getRequestedByUserId(), null, req.getShopId(), "QUOTATION", qResp.getId(), "system");
        return qResp;
    }

    @Transactional
    public QuotationResponse updateStatus(Long id, QuotationStatus newStatus, Long requestedByUserId) {
        roleGuard.requireActiveUser(requestedByUserId);
        Quotation q = findEntityById(id);
        if (q.getStatus() == QuotationStatus.CONVERTED)
            throw new BusinessException("Cannot change status of a converted quotation");
        q.setStatus(newStatus);
        return toResponse(quotationRepository.save(q));
    }

    @Transactional
    public BillResponse convertToBill(Long quotationId, ConvertQuotationRequest req) {
        User requester = roleGuard.requireActiveUser(req.getRequestedByUserId());
        Quotation q = findEntityById(quotationId);

        if (q.getStatus() == QuotationStatus.CONVERTED)
            throw new BusinessException("This quotation has already been converted to a bill");
        if (q.getStatus() == QuotationStatus.REJECTED)
            throw new BusinessException("Cannot convert a rejected quotation");

        // Build a BillRequest from quotation data
        BillRequest billReq = new BillRequest();
        billReq.setShopId(q.getShop().getId());
        billReq.setCreatedByUserId(req.getRequestedByUserId());
        billReq.setCustomerId(q.getCustomer() != null ? q.getCustomer().getId() : null);
        billReq.setDiscountPercent(q.getDiscountPercent());
        billReq.setPaidAmount(req.getPaidAmount() != null ? req.getPaidAmount() : BigDecimal.ZERO);
        billReq.setPaymentMode(req.getPaymentMode());
        billReq.setManualEntry(req.getIsManualEntry() != null && req.getIsManualEntry());
        billReq.setManualInvoiceNumber(req.getManualInvoiceNumber());

        List<BillItemRequest> items = q.getItems().stream().map(i -> {
            BillItemRequest bir = new BillItemRequest();
            if (i.getProduct() != null) {
                bir.setProductId(i.getProduct().getId());
            } else {
                throw new BusinessException("Item '" + i.getProductName()
                        + "' is no longer linked to a product. Edit the quotation before converting.");
            }
            bir.setQuantity(i.getQuantity());
            return bir;
        }).collect(Collectors.toList());
        billReq.setItems(items);

        BillResponse bill = billService.createBill(billReq);

        q.setStatus(QuotationStatus.CONVERTED);
        // We store bill reference via ID lookup — avoid circular bean dependency by not injecting BillRepository here
        quotationRepository.save(q);

        return bill;
    }

    public List<QuotationResponse> getByShop(Long shopId) {
        return quotationRepository.findByShopIdOrderByCreatedAtDesc(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<QuotationResponse> getByShopAndStatus(Long shopId, QuotationStatus status) {
        return quotationRepository.findByShopIdAndStatusOrderByCreatedAtDesc(shopId, status)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public QuotationResponse getById(Long id) { return toResponse(findEntityById(id)); }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private String generateQuotationNumber(Long shopId) {
        int next = (quotationRepository.findMaxSequenceByShopId(shopId) != null
                ? quotationRepository.findMaxSequenceByShopId(shopId) : 0) + 1;
        return String.format("QT%06d", next);
    }

    private Quotation findEntityById(Long id) {
        return quotationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Quotation not found: " + id));
    }

    QuotationResponse toResponse(Quotation q) {
        List<QuotationItemResponse> items = q.getItems().stream().map(i ->
                QuotationItemResponse.builder()
                        .id(i.getId()).productId(i.getProduct() != null ? i.getProduct().getId() : null)
                        .productName(i.getProductName()).quantity(i.getQuantity()).unit(i.getUnit())
                        .unitPrice(i.getUnitPrice()).totalPrice(i.getTotalPrice()).build()
        ).collect(Collectors.toList());

        return QuotationResponse.builder()
                .id(q.getId()).quotationNumber(q.getQuotationNumber()).shopId(q.getShop().getId())
                .customerId(q.getCustomer() != null ? q.getCustomer().getId() : null)
                .customerName(q.getCustomerName()).customerPhone(q.getCustomerPhone())
                .items(items).subtotal(q.getSubtotal()).discountPercent(q.getDiscountPercent())
                .discountAmount(q.getDiscountAmount()).totalAmount(q.getTotalAmount())
                .status(q.getStatus()).validUntil(q.getValidUntil())
                .notes(q.getNotes()).termsAndConditions(q.getTermsAndConditions())
                .convertedBillId(q.getConvertedBill() != null ? q.getConvertedBill().getId() : null)
                .createdByName(q.getCreatedBy() != null ? q.getCreatedBy().getName() : null)
                .createdAt(q.getCreatedAt()).updatedAt(q.getUpdatedAt()).build();
    }
}
