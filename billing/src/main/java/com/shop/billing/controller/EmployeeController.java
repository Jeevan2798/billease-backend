package com.shop.billing.controller;

import com.shop.billing.dto.request.EmployeeExitRequest;
import com.shop.billing.dto.request.EmployeeRequest;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.EmployeeResponse;
import com.shop.billing.security.SecurityContext;
import com.shop.billing.service.EmployeeService;
import com.shop.billing.service.RequestValidator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private final EmployeeService  employeeService;
    private final RequestValidator validator;

    @PostMapping
    public ResponseEntity<ApiResponse<EmployeeResponse>> add(
            @Valid @RequestBody EmployeeRequest request, HttpServletRequest req) {
        request.setPerformedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Employee added", employeeService.addEmployee(request)));
    }

    @GetMapping("/shop/{shopId}")
    public ResponseEntity<ApiResponse<List<EmployeeResponse>>> getActive(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAnyActiveUser(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(employeeService.getActiveEmployees(shopId)));
    }

    @GetMapping("/shop/{shopId}/all")
    public ResponseEntity<ApiResponse<List<EmployeeResponse>>> getAll(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAdminRead(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(employeeService.getAllEmployees(shopId)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<EmployeeResponse>> update(
            @PathVariable Long id, @Valid @RequestBody EmployeeRequest request, HttpServletRequest req) {
        request.setPerformedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.ok(ApiResponse.success("Employee updated", employeeService.updateEmployee(id, request)));
    }

    @PatchMapping("/{id}/exit")
    public ResponseEntity<ApiResponse<EmployeeResponse>> markExit(
            @PathVariable Long id, @RequestBody EmployeeExitRequest request, HttpServletRequest req) {
        request.setPerformedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.ok(ApiResponse.success("Employee marked as exited", employeeService.markExit(id, request)));
    }
}
