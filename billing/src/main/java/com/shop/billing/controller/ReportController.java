package com.shop.billing.controller;

import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.SalesReportResponse;
import com.shop.billing.service.ReportService;
import com.shop.billing.service.RequestValidator;
import com.shop.billing.security.SecurityContext;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService    reportService;
    private final RequestValidator validator;

    @GetMapping("/shop/{shopId}/daily")
    public ResponseEntity<ApiResponse<SalesReportResponse>> getDailyReport(
            @PathVariable Long shopId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                reportService.getDailyReport(shopId, date != null ? date : LocalDate.now())));
    }

    @GetMapping("/shop/{shopId}/weekly")
    public ResponseEntity<ApiResponse<SalesReportResponse>> getWeeklyReport(
            @PathVariable Long shopId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart,
            HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                reportService.getWeeklyReport(shopId, weekStart)));
    }

    @GetMapping("/shop/{shopId}/monthly")
    public ResponseEntity<ApiResponse<SalesReportResponse>> getMonthlyReport(
            @PathVariable Long shopId,
            @RequestParam int year,
            @RequestParam int month,
            HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                reportService.getMonthlyReport(shopId, year, month)));
    }

    @GetMapping("/shop/{shopId}/custom")
    public ResponseEntity<ApiResponse<SalesReportResponse>> getCustomReport(
            @PathVariable Long shopId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                reportService.getCustomRangeReport(shopId, from, to)));
    }
}
