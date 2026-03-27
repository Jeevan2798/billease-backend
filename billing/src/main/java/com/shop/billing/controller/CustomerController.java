package com.shop.billing.controller;

import com.shop.billing.dto.request.CustomerRequest;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.CustomerResponse;
import com.shop.billing.service.CustomerService;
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
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService  customerService;
    private final RequestValidator validator;

    @PostMapping
    public ResponseEntity<ApiResponse<CustomerResponse>> createCustomer(
            @Valid @RequestBody CustomerRequest request, HttpServletRequest req) {
        request.setPerformedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Customer created successfully",
                        customerService.createCustomer(request)));
    }

    @GetMapping("/shop/{shopId}")
    public ResponseEntity<ApiResponse<List<CustomerResponse>>> getCustomersByShop(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAnyActiveUser(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                customerService.getCustomersByShop(shopId)));
    }

    @GetMapping("/shop/{shopId}/pending-dues")
    public ResponseEntity<ApiResponse<List<CustomerResponse>>> getCustomersWithPendingDues(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAnyActiveUser(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                customerService.getCustomersWithPendingDues(shopId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerResponse>> getCustomerById(
            @PathVariable Long id, HttpServletRequest req) {
        validator.requireAnyActiveUserForCustomer(SecurityContext.requireUserId(req), id);
        return ResponseEntity.ok(ApiResponse.success(
                customerService.getCustomerById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CustomerResponse>> updateCustomer(
            @PathVariable Long id,
            @Valid @RequestBody CustomerRequest request, HttpServletRequest req) {
        request.setPerformedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.ok(ApiResponse.success("Customer updated successfully",
                customerService.updateCustomer(id, request)));
    }
}
