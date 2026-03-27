package com.shop.billing.controller;

import com.shop.billing.dto.request.ProductRequest;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.ProductResponse;
import com.shop.billing.service.ProductService;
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
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService   productService;
    private final RequestValidator validator;

    @PostMapping
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
            @Valid @RequestBody ProductRequest request, HttpServletRequest req) {
        request.setPerformedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Product created successfully",
                        productService.createProduct(request)));
    }

    @GetMapping("/shop/{shopId}")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getProductsByShop(
            @PathVariable Long shopId,
            @RequestParam(required = false) String category,
            HttpServletRequest req) {
        validator.requireAnyActiveUser(SecurityContext.requireUserId(req), shopId);
        List<ProductResponse> products = category != null
                ? productService.getProductsByCategory(shopId, category)
                : productService.getProductsByShop(shopId);
        return ResponseEntity.ok(ApiResponse.success(products));
    }

    @GetMapping("/shop/{shopId}/low-stock")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getLowStockProducts(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAnyActiveUser(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                productService.getLowStockProducts(shopId)));
    }

    @GetMapping("/shop/{shopId}/categories")
    public ResponseEntity<ApiResponse<List<String>>> getCategories(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAnyActiveUser(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                productService.getCategoriesByShop(shopId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductById(
            @PathVariable Long id, HttpServletRequest req) {
        validator.requireAnyActiveUserForProduct(SecurityContext.requireUserId(req), id);
        return ResponseEntity.ok(ApiResponse.success(
                productService.getProductById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request, HttpServletRequest req) {
        request.setPerformedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.ok(ApiResponse.success("Product updated successfully",
                productService.updateProduct(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductResponse>> deactivateProduct(
            @PathVariable Long id, HttpServletRequest req) {
        return ResponseEntity.ok(ApiResponse.success("Product deactivated",
                productService.deactivateProduct(id, SecurityContext.requireUserId(req))));
    }
}
