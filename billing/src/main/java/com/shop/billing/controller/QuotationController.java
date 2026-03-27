package com.shop.billing.controller;

import com.shop.billing.dto.request.ConvertQuotationRequest;
import com.shop.billing.dto.request.QuotationRequest;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.BillResponse;
import com.shop.billing.dto.response.QuotationResponse;
import com.shop.billing.enums.QuotationStatus;
import com.shop.billing.service.QuotationService;
import com.shop.billing.service.RequestValidator;
import com.shop.billing.security.SecurityContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/quotations")
@RequiredArgsConstructor
public class QuotationController {

    private final QuotationService quotationService;
    private final RequestValidator validator;

    @PostMapping
    public ResponseEntity<ApiResponse<QuotationResponse>> create(
            @Valid @RequestBody QuotationRequest request, HttpServletRequest req) {
        request.setRequestedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Quotation created",
                        quotationService.createQuotation(request)));
    }

    @GetMapping("/shop/{shopId}")
    public ResponseEntity<ApiResponse<List<QuotationResponse>>> getByShop(
            @PathVariable Long shopId,
            @RequestParam(required = false) QuotationStatus status,
            HttpServletRequest req) {
        validator.requireAnyActiveUser(SecurityContext.requireUserId(req), shopId);
        List<QuotationResponse> result = status != null
                ? quotationService.getByShopAndStatus(shopId, status)
                : quotationService.getByShop(shopId);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<QuotationResponse>> getById(
            @PathVariable Long id, HttpServletRequest req) {
        validator.requireAnyActiveUserForQuotation(SecurityContext.requireUserId(req), id);
        return ResponseEntity.ok(ApiResponse.success(
                quotationService.getById(id)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<QuotationResponse>> updateStatus(
            @PathVariable Long id,
            @RequestParam QuotationStatus status,
            HttpServletRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Status updated",
                quotationService.updateStatus(id, status, SecurityContext.requireUserId(req))));
    }

    @PostMapping("/{id}/convert")
    public ResponseEntity<ApiResponse<BillResponse>> convertToBill(
            @PathVariable Long id,
            @Valid @RequestBody ConvertQuotationRequest request, HttpServletRequest req) {
        request.setRequestedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Quotation converted to bill",
                        quotationService.convertToBill(id, request)));
    }
}
