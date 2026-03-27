package com.shop.billing.controller;

import com.shop.billing.dto.request.StockPurchaseRequest;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.StockPurchaseResponse;
import com.shop.billing.service.RequestValidator;
import com.shop.billing.service.StockPurchaseService;
import com.shop.billing.security.SecurityContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stock-purchases")
@RequiredArgsConstructor
public class StockPurchaseController {

    private final StockPurchaseService stockPurchaseService;
    private final RequestValidator     validator;

    @PostMapping
    public ResponseEntity<ApiResponse<StockPurchaseResponse>> recordPurchase(
            @Valid @RequestBody StockPurchaseRequest request, HttpServletRequest req) {
        request.setPerformedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Stock purchase recorded successfully",
                        stockPurchaseService.recordPurchase(request)));
    }

    @GetMapping("/shop/{shopId}")
    public ResponseEntity<ApiResponse<List<StockPurchaseResponse>>> getPurchasesByShop(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                stockPurchaseService.getPurchasesByShop(shopId)));
    }

    @GetMapping("/product/{productId}")
    public ResponseEntity<ApiResponse<List<StockPurchaseResponse>>> getPurchasesByProduct(
            @PathVariable Long productId, HttpServletRequest req) {
        validator.requireAnyActiveUserForProduct(SecurityContext.requireUserId(req), productId);
        return ResponseEntity.ok(ApiResponse.success(
                stockPurchaseService.getPurchasesByProduct(productId)));
    }
}
