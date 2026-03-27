package com.shop.billing.controller;

import com.shop.billing.dto.request.ShopRequest;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.ShopResponse;
import com.shop.billing.service.ShopService;
import com.shop.billing.security.SecurityContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/shops")
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shopService;

    /** ADMIN only — requestedByUserId required in body */
    @PostMapping
    public ResponseEntity<ApiResponse<ShopResponse>> createShop(
            @Valid @RequestBody ShopRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Shop created successfully",
                        shopService.createShop(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ShopResponse>>> getAllShops() {
        return ResponseEntity.ok(ApiResponse.success(shopService.getAllShops()));
    }

    /**
     * GET /api/shops/active-names
     * Public endpoint — no JWT required.
     * Returns only names of active shops for the login page dropdown.
     */
    @GetMapping("/active-names")
    public ResponseEntity<ApiResponse<List<String>>> getActiveShopNames() {
        return ResponseEntity.ok(ApiResponse.success(shopService.getActiveShopNames()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ShopResponse>> getShopById(
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(shopService.getShopById(id)));
    }

    /** ADMIN only — requestedByUserId required in body */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ShopResponse>> updateShop(
            @PathVariable Long id,
            @Valid @RequestBody ShopRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Shop updated successfully",
                shopService.updateShop(id, request)));
    }
}
