package com.shop.billing.controller;

import com.shop.billing.dto.request.PaymentRequest;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.PaymentResponse;
import com.shop.billing.service.PaymentService;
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
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService   paymentService;
    private final RequestValidator validator;

    @PostMapping
    public ResponseEntity<ApiResponse<PaymentResponse>> recordPayment(
            @Valid @RequestBody PaymentRequest request, HttpServletRequest req) {
        request.setCreatedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Payment recorded successfully",
                        paymentService.recordPayment(request)));
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getPaymentsByCustomer(
            @PathVariable Long customerId, HttpServletRequest req) {
        validator.requireAnyActiveUserForPaymentByCustomer(SecurityContext.requireUserId(req), customerId);
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.getPaymentsByCustomer(customerId)));
    }

    @GetMapping("/bill/{billId}")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getPaymentsByBill(
            @PathVariable Long billId, HttpServletRequest req) {
        validator.requireAnyActiveUserForPaymentByBill(SecurityContext.requireUserId(req), billId);
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.getPaymentsByBill(billId)));
    }

    @GetMapping("/shop/{shopId}")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getPaymentsByShop(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAnyActiveUser(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                paymentService.getPaymentsByShop(shopId)));
    }
}
