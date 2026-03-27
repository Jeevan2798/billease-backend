package com.shop.billing.controller;

import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.LedgerResponse;
import com.shop.billing.exception.ResourceNotFoundException;
import com.shop.billing.repository.CustomerRepository;
import com.shop.billing.repository.SupplierRepository;
import com.shop.billing.service.LedgerService;
import com.shop.billing.service.RequestValidator;
import com.shop.billing.security.SecurityContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/ledger")
@RequiredArgsConstructor
public class LedgerController {

    private final LedgerService      ledgerService;
    private final RequestValidator   validator;
    private final CustomerRepository customerRepository;
    private final SupplierRepository supplierRepository;

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<ApiResponse<LedgerResponse>> customerLedger(
            @PathVariable Long customerId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            HttpServletRequest req) {
        Long shopId = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + customerId))
                .getShop().getId();
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                ledgerService.getCustomerLedger(customerId, from, to)));
    }

    @GetMapping("/supplier/{supplierId}")
    public ResponseEntity<ApiResponse<LedgerResponse>> supplierLedger(
            @PathVariable Long supplierId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            HttpServletRequest req) {
        Long shopId = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found: " + supplierId))
                .getShop().getId();
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                ledgerService.getSupplierLedger(supplierId, from, to)));
    }

    @GetMapping("/shop/{shopId}")
    public ResponseEntity<ApiResponse<LedgerResponse>> shopLedger(
            @PathVariable Long shopId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                ledgerService.getShopLedger(shopId, from, to)));
    }

    @GetMapping("/combined/{shopId}")
    public ResponseEntity<ApiResponse<LedgerResponse>> combinedLedger(
            @PathVariable Long shopId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                ledgerService.getCombinedLedger(shopId, from, to)));
    }
}
