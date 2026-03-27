package com.shop.billing.controller;

import com.shop.billing.dto.request.ExpenseCategoryRequest;
import com.shop.billing.dto.request.ExpenseRequest;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.ExpenseCategoryResponse;
import com.shop.billing.dto.response.ExpenseResponse;
import com.shop.billing.service.ExpenseService;
import com.shop.billing.service.RequestValidator;
import com.shop.billing.security.SecurityContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/expenses")
@RequiredArgsConstructor
public class ExpenseController {

    private final ExpenseService   expenseService;
    private final RequestValidator validator;

    // ── Categories ─────────────────────────────────────────────────────────────

    @PostMapping("/categories")
    public ResponseEntity<ApiResponse<ExpenseCategoryResponse>> createCategory(
            @Valid @RequestBody ExpenseCategoryRequest request, HttpServletRequest req) {
        request.setRequestedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Category created",
                        expenseService.createCategory(request)));
    }

    @GetMapping("/categories/shop/{shopId}")
    public ResponseEntity<ApiResponse<List<ExpenseCategoryResponse>>> getCategories(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                expenseService.getCategoriesByShop(shopId)));
    }

    @PutMapping("/categories/{id}")
    public ResponseEntity<ApiResponse<ExpenseCategoryResponse>> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody ExpenseCategoryRequest request, HttpServletRequest req) {
        request.setRequestedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.ok(ApiResponse.success("Category updated",
                expenseService.updateCategory(id, request)));
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(
            @PathVariable Long id, HttpServletRequest req) {
        expenseService.deleteCategory(id, SecurityContext.requireUserId(req));
        return ResponseEntity.ok(ApiResponse.success("Category deleted"));
    }

    // ── Expenses ───────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<ApiResponse<ExpenseResponse>> createExpense(
            @Valid @RequestBody ExpenseRequest request, HttpServletRequest req) {
        request.setRequestedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Expense recorded",
                        expenseService.createExpense(request)));
    }

    @GetMapping("/shop/{shopId}")
    public ResponseEntity<ApiResponse<List<ExpenseResponse>>> getByShop(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                expenseService.getByShop(shopId)));
    }

    @GetMapping("/shop/{shopId}/range")
    public ResponseEntity<ApiResponse<List<ExpenseResponse>>> getByDateRange(
            @PathVariable Long shopId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                expenseService.getByDateRange(shopId, from, to)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteExpense(
            @PathVariable Long id, HttpServletRequest req) {
        expenseService.deleteExpense(id, SecurityContext.requireUserId(req));
        return ResponseEntity.ok(ApiResponse.success("Expense deleted"));
    }
}
