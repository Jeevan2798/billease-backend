package com.shop.billing.controller;

import com.shop.billing.dto.request.AttendanceRequest;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.AttendanceResponse;
import com.shop.billing.dto.response.AttendanceSummaryResponse;
import com.shop.billing.security.SecurityContext;
import com.shop.billing.service.AttendanceService;
import com.shop.billing.service.RequestValidator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final RequestValidator  validator;

    @PostMapping
    public ResponseEntity<ApiResponse<List<AttendanceResponse>>> markAttendance(
            @Valid @RequestBody AttendanceRequest request, HttpServletRequest req) {
        request.setMarkedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.ok(ApiResponse.success("Attendance marked",
                attendanceService.markAttendance(request)));
    }

    @GetMapping("/shop/{shopId}/date/{date}")
    public ResponseEntity<ApiResponse<List<AttendanceResponse>>> getByDate(
            @PathVariable Long shopId,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            HttpServletRequest req) {
        validator.requireAnyActiveUser(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                attendanceService.getAttendanceByDate(shopId, date)));
    }

    @GetMapping("/shop/{shopId}/range")
    public ResponseEntity<ApiResponse<List<AttendanceResponse>>> getShopRange(
            @PathVariable Long shopId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                attendanceService.getShopAttendance(shopId, from, to)));
    }

    @GetMapping("/employee/{employeeId}/summary")
    public ResponseEntity<ApiResponse<AttendanceSummaryResponse>> getEmployeeSummary(
            @PathVariable Long employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            HttpServletRequest req) {
        // employee belongs to a shop — validator will check ownership
        validator.requireAnyActiveUserForEmployee(SecurityContext.requireUserId(req), employeeId);
        return ResponseEntity.ok(ApiResponse.success(
                attendanceService.getEmployeeSummary(employeeId, from, to)));
    }
}
