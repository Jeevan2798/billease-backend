package com.shop.billing.service;

import com.shop.billing.dto.request.*;
import com.shop.billing.dto.response.*;
import com.shop.billing.entity.*;
import com.shop.billing.exception.*;
import com.shop.billing.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final ExpenseRepository         expenseRepository;
    private final ExpenseCategoryRepository categoryRepository;
    private final ShopService               shopService;
    private final RoleGuard                 roleGuard;
    private final AuditLogService           auditLogService;

    // ── Category management ───────────────────────────────────────────────────
    public ExpenseCategoryResponse createCategory(ExpenseCategoryRequest req) {
        roleGuard.requireAdmin(req.getRequestedByUserId());
        Shop shop = shopService.findById(req.getShopId());
        if (categoryRepository.existsByNameAndShopId(req.getName(), req.getShopId()))
            throw new BusinessException("Category '" + req.getName() + "' already exists");
        ExpenseCategory cat = ExpenseCategory.builder()
                .name(req.getName()).description(req.getDescription())
                .color(req.getColor()).shop(shop).active(true).build();
        return toCatResponse(categoryRepository.save(cat));
    }

    public List<ExpenseCategoryResponse> getCategoriesByShop(Long shopId) {
        return categoryRepository.findByShopIdAndActiveTrue(shopId)
                .stream().map(this::toCatResponse).collect(Collectors.toList());
    }

    public ExpenseCategoryResponse updateCategory(Long id, ExpenseCategoryRequest req) {
        roleGuard.requireAdmin(req.getRequestedByUserId());
        ExpenseCategory cat = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
        cat.setName(req.getName()); cat.setDescription(req.getDescription()); cat.setColor(req.getColor());
        return toCatResponse(categoryRepository.save(cat));
    }

    public void deleteCategory(Long id, Long requestedByUserId) {
        roleGuard.requireAdmin(requestedByUserId);
        ExpenseCategory cat = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
        cat.setActive(false);
        categoryRepository.save(cat);
    }

    // ── Expense CRUD ──────────────────────────────────────────────────────────
    public ExpenseResponse createExpense(ExpenseRequest req) {
        User requester = roleGuard.requireAdmin(req.getRequestedByUserId());
        Shop shop = shopService.findById(req.getShopId());
        roleGuard.requireSameShop(requester, shop.getId());
        ExpenseCategory cat = categoryRepository.findById(req.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        Expense expense = Expense.builder()
                .shop(shop).category(cat).description(req.getDescription())
                .amount(req.getAmount()).paymentMode(req.getPaymentMode())
                .expenseType(req.getExpenseType()).expenseDate(req.getExpenseDate())
                .paidTo(req.getPaidTo()).notes(req.getNotes()).createdBy(requester).build();
        ExpenseResponse expResp = toResponse(expenseRepository.save(expense));
        auditLogService.log("EXPENSE_RECORD",
                "Expense recorded: ₹" + expResp.getAmount() + " category=" + expResp.getCategoryName(),
                req.getRequestedByUserId(), null, shop.getId(), "EXPENSE", expResp.getId(), "system");
        return expResp;
    }

    public List<ExpenseResponse> getByShop(Long shopId) {
        return expenseRepository.findByShopIdOrderByExpenseDateDescCreatedAtDesc(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<ExpenseResponse> getByDateRange(Long shopId, LocalDate from, LocalDate to) {
        return expenseRepository.findByShopIdAndDateRange(shopId, from, to)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public void deleteExpense(Long id, Long requestedByUserId) {
        log.info("deleteExpense: id={}", id);
        roleGuard.requireAdmin(requestedByUserId);
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found: " + id));
        expenseRepository.delete(expense);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    ExpenseCategoryResponse toCatResponse(ExpenseCategory c) {
        return ExpenseCategoryResponse.builder()
                .id(c.getId()).name(c.getName()).description(c.getDescription())
                .color(c.getColor()).shopId(c.getShop().getId()).active(c.isActive()).build();
    }

    ExpenseResponse toResponse(Expense e) {
        return ExpenseResponse.builder()
                .id(e.getId()).shopId(e.getShop().getId())
                .categoryId(e.getCategory().getId()).categoryName(e.getCategory().getName())
                .categoryColor(e.getCategory().getColor())
                .description(e.getDescription()).amount(e.getAmount())
                .paymentMode(e.getPaymentMode()).expenseType(e.getExpenseType())
                .expenseDate(e.getExpenseDate()).paidTo(e.getPaidTo()).notes(e.getNotes())
                .createdByName(e.getCreatedBy() != null ? e.getCreatedBy().getName() : null)
                .createdAt(e.getCreatedAt()).build();
    }
}
