package com.shop.billing.controller;

import com.shop.billing.dto.request.BillRequest;
import com.shop.billing.dto.request.CancelBillRequest;
import com.shop.billing.dto.response.ApiResponse;
import com.shop.billing.dto.response.BillResponse;
import com.shop.billing.service.BillService;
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
@RequestMapping("/api/bills")
@RequiredArgsConstructor
public class BillController {

    private final BillService      billService;
    private final RequestValidator validator;

    @PostMapping
    public ResponseEntity<ApiResponse<BillResponse>> createBill(
            @Valid @RequestBody BillRequest request, HttpServletRequest req) {
        request.setCreatedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Bill created successfully",
                        billService.createBill(request)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BillResponse>> getBillById(
            @PathVariable Long id, HttpServletRequest req) {
        // Auth-first: verify ownership before fetching data (prevents timing-based enumeration)
        validator.requireAnyActiveUserForBill(SecurityContext.requireUserId(req), id);
        return ResponseEntity.ok(ApiResponse.success(billService.getBillById(id)));
    }

    @GetMapping("/invoice/{invoiceNumber}")
    public ResponseEntity<ApiResponse<BillResponse>> getBillByInvoiceNumber(
            @PathVariable String invoiceNumber, HttpServletRequest req) {
        // Invoice numbers are sequential (INV000001 etc) — fetch then validate
        // is acceptable here since enumeration only reveals invoice numbers, not data.
        // Still enforce shop ownership before returning data.
        BillResponse bill = billService.getBillByInvoiceNumber(invoiceNumber);
        validator.requireAnyActiveUser(SecurityContext.requireUserId(req), bill.getShopId());
        return ResponseEntity.ok(ApiResponse.success(bill));
    }

    @GetMapping("/shop/{shopId}")
    public ResponseEntity<ApiResponse<List<BillResponse>>> getBillsByShop(
            @PathVariable Long shopId, HttpServletRequest req) {
        validator.requireAnyActiveUser(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                billService.getBillsByShop(shopId)));
    }

    @GetMapping("/shop/{shopId}/customer/{customerId}")
    public ResponseEntity<ApiResponse<List<BillResponse>>> getBillsByCustomer(
            @PathVariable Long shopId, @PathVariable Long customerId,
            HttpServletRequest req) {
        validator.requireAnyActiveUser(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                billService.getBillsByCustomer(shopId, customerId)));
    }

    @GetMapping("/shop/{shopId}/date-range")
    public ResponseEntity<ApiResponse<List<BillResponse>>> getBillsByDateRange(
            @PathVariable Long shopId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            HttpServletRequest req) {
        validator.requireAnyActiveUser(SecurityContext.requireUserId(req), shopId);
        return ResponseEntity.ok(ApiResponse.success(
                billService.getBillsByDateRange(shopId, from, to)));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<BillResponse>> cancelBill(
            @PathVariable Long id,
            @Valid @RequestBody CancelBillRequest request, HttpServletRequest req) {
        request.setRequestedByUserId(SecurityContext.requireUserId(req));
        return ResponseEntity.ok(ApiResponse.success("Bill cancelled successfully",
                billService.cancelBill(id, request)));
    }
}
