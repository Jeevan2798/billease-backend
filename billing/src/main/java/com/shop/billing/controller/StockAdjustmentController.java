package com.shop.billing.controller;

import com.shop.billing.dto.request.StockAdjustmentRequest;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.StockAdjustmentResponse;
import com.shop.billing.service.RequestValidator;
import com.shop.billing.service.StockAdjustmentService;
import com.shop.billing.security.SecurityContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stock-adjustments")
@RequiredArgsConstructor
public class StockAdjustmentController {

    private final StockAdjustmentService service;
    private final RequestValidator       validator;

    @PostMapping
    public ResponseEntity<ApiResponse<StockAdjustmentResponse>> adjust(
            @Valid @RequestBody StockAdjustmentRequest request, HttpServletRequest req) {
        request.setRequestedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Stock adjusted",
                        service.adjust(request)));
    }

    @GetMapping("/shop/{shopId}")
    public ResponseEntity<ApiResponse<List<StockAdjustmentResponse>>> getByShop(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(service.getByShop(shopId)));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<ApiResponse<List<StockAdjustmentResponse>>> getByProduct(
            @PathVariable Long productId, HttpServletRequest req) {
        validator.requireAnyActiveUserForProduct(SecurityContext.requireUserId(req), productId);
        return ResponseEntity.ok(ApiResponse.success(service.getByProduct(productId)));
    }
}
