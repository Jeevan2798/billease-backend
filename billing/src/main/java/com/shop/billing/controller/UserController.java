package com.shop.billing.controller;

import com.shop.billing.dto.request.UserRequest;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.UserResponse;
import com.shop.billing.service.RequestValidator;
import com.shop.billing.service.UserService;
import com.shop.billing.security.SecurityContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService      userService;
    private final RequestValidator validator;

    @PostMapping
    public ResponseEntity<ApiResponse<UserResponse>> createUser(
            @Valid @RequestBody UserRequest request, HttpServletRequest req) {
        request.setRequestedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("User created successfully",
                        userService.createUser(request)));
    }

    @GetMapping("/shop/{shopId}")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getUsersByShop(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                userService.getUsersByShop(shopId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(
            @PathVariable Long id, HttpServletRequest req) {
        validator.requireAnyActiveUserForUser(SecurityContext.requireUserId(req), id);
        return ResponseEntity.ok(ApiResponse.success(
                userService.getUserById(id)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> deactivateUser(
            @PathVariable Long id, HttpServletRequest req) {
        return ResponseEntity.ok(ApiResponse.success("User deactivated",
                userService.deactivateUser(id, SecurityContext.requireUserId(req))));
    }
}
