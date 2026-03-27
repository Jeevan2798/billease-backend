package com.shop.billing.controller;

import com.shop.billing.dto.request.SupplierPaymentRequest;
import com.shop.billing.dto.request.SupplierPurchaseRequest;
import com.shop.billing.dto.request.SupplierRequest;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.LedgerResponse;
import com.shop.billing.dto.response.SupplierPaymentResponse;
import com.shop.billing.dto.response.SupplierPurchaseResponse;
import com.shop.billing.dto.response.SupplierResponse;
import com.shop.billing.service.LedgerService;
import com.shop.billing.service.RequestValidator;
import com.shop.billing.service.SupplierPurchaseService;
import com.shop.billing.service.SupplierService;
import com.shop.billing.security.SecurityContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
@RequiredArgsConstructor
public class SupplierController {

    private final SupplierService         supplierService;
    private final SupplierPurchaseService purchaseService;
    private final LedgerService           ledgerService;
    private final RequestValidator        validator;

    @PostMapping
    public ResponseEntity<ApiResponse<SupplierResponse>> create(
            @Valid @RequestBody SupplierRequest request, HttpServletRequest req) {
        request.setRequestedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Supplier created",
                        supplierService.createSupplier(request)));
    }

    @GetMapping("/shop/{shopId}")
    public ResponseEntity<ApiResponse<List<SupplierResponse>>> getByShop(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                supplierService.getByShop(shopId)));
    }

    @GetMapping("/shop/{shopId}/pending-balance")
    public ResponseEntity<ApiResponse<List<SupplierResponse>>> getPendingBalance(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                supplierService.getSuppliersWithPendingBalance(shopId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SupplierResponse>> getById(
            @PathVariable Long id, HttpServletRequest req) {
        validator.requireAdminReadForSupplier(SecurityContext.requireUserId(req), id);
        return ResponseEntity.ok(ApiResponse.success(
                supplierService.getById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<SupplierResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody SupplierRequest request, HttpServletRequest req) {
        request.setRequestedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.ok(ApiResponse.success("Supplier updated",
                supplierService.updateSupplier(id, request)));
    }

    // ── Purchases ─────────────────────────────────────────────────────────────

    @PostMapping("/purchases")
    public ResponseEntity<ApiResponse<SupplierPurchaseResponse>> recordPurchase(
            @Valid @RequestBody SupplierPurchaseRequest request, HttpServletRequest req) {
        request.setRequestedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Purchase recorded",
                        purchaseService.recordPurchase(request)));
    }

    @GetMapping("/purchases/shop/{shopId}")
    public ResponseEntity<ApiResponse<List<SupplierPurchaseResponse>>> getPurchasesByShop(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                purchaseService.getByShop(shopId)));
    }

    @GetMapping("/{supplierId}/purchases")
    public ResponseEntity<ApiResponse<List<SupplierPurchaseResponse>>> getPurchasesBySupplier(
            @PathVariable Long supplierId, HttpServletRequest req) {
        validator.requireAdminReadForSupplier(SecurityContext.requireUserId(req), supplierId);
        return ResponseEntity.ok(ApiResponse.success(
                purchaseService.getBySupplier(supplierId)));
    }

    @GetMapping("/purchases/{id}")
    public ResponseEntity<ApiResponse<SupplierPurchaseResponse>> getPurchaseById(
            @PathVariable Long id, HttpServletRequest req) {
        validator.requireAdminReadForSupplierPurchase(SecurityContext.requireUserId(req), id);
        return ResponseEntity.ok(ApiResponse.success(
                purchaseService.getById(id)));
    }

    @PostMapping("/payments")
    public ResponseEntity<ApiResponse<SupplierPaymentResponse>> recordPayment(
            @Valid @RequestBody SupplierPaymentRequest request, HttpServletRequest req) {
        request.setRequestedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Payment recorded",
                        purchaseService.recordPayment(request)));
    }

    @GetMapping("/{supplierId}/payments")
    public ResponseEntity<ApiResponse<List<SupplierPaymentResponse>>> getPayments(
            @PathVariable Long supplierId, HttpServletRequest req) {
        validator.requireAdminReadForSupplier(SecurityContext.requireUserId(req), supplierId);
        return ResponseEntity.ok(ApiResponse.success(
                purchaseService.getPaymentsBySupplier(supplierId)));
    }

    @GetMapping("/{supplierId}/ledger")
    public ResponseEntity<ApiResponse<LedgerResponse>> getSupplierLedger(
            @PathVariable Long supplierId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            HttpServletRequest req) {
        validator.requireAdminReadForSupplier(SecurityContext.requireUserId(req), supplierId);
        return ResponseEntity.ok(ApiResponse.success(
                ledgerService.getSupplierLedger(supplierId, from, to)));
    }
}
