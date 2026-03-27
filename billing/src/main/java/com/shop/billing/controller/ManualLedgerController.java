package com.shop.billing.controller;

import com.shop.billing.dto.request.ManualLedgerEntryRequest;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.ManualLedgerEntryResponse;
import com.shop.billing.security.SecurityContext;
import com.shop.billing.service.ManualLedgerService;
import com.shop.billing.service.RequestValidator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/manual-ledger")
@RequiredArgsConstructor
public class ManualLedgerController {

    private final ManualLedgerService service;
    private final RequestValidator    validator;

    @PostMapping
    public ResponseEntity<ApiResponse<ManualLedgerEntryResponse>> addEntry(
            @Valid @RequestBody ManualLedgerEntryRequest request, HttpServletRequest req) {
        request.setCreatedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Ledger entry added", service.addEntry(request)));
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<ApiResponse<List<ManualLedgerEntryResponse>>> getByCustomer(
            @PathVariable Long customerId, HttpServletRequest req) {
        validator.requireAnyActiveUserForCustomer(SecurityContext.requireUserId(req), customerId);
        return ResponseEntity.ok(ApiResponse.success(service.getByCustomer(customerId)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteEntry(
            @PathVariable Long id, HttpServletRequest req) {
        service.deleteEntry(id, SecurityContext.requireUserId(req));
        return ResponseEntity.ok(ApiResponse.success("Entry deleted"));
    }
}
