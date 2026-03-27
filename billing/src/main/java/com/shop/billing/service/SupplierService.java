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
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final ShopService shopService;
    private final RoleGuard roleGuard;
    private final AuditLogService auditLogService;

    public SupplierResponse createSupplier(SupplierRequest req) {
        User requester = roleGuard.requireAdmin(req.getRequestedByUserId());
        roleGuard.requireSameShop(requester, req.getShopId());

        if (req.getPhone() != null && !req.getPhone().isBlank()
                && supplierRepository.existsByPhoneAndShopId(req.getPhone(), req.getShopId()))
            throw new BusinessException("Supplier with phone " + req.getPhone() + " already exists");

        Shop shop = shopService.findById(req.getShopId());
        Supplier s = Supplier.builder()
                .name(req.getName()).phone(req.getPhone()).email(req.getEmail())
                .address(req.getAddress()).gstNumber(req.getGstNumber())
                .outstandingBalance(BigDecimal.ZERO).shop(shop).createdBy(requester).active(true).build();
        SupplierResponse supResp = toResponse(supplierRepository.save(s));
        auditLogService.log("SUPPLIER_CREATE",
                "Supplier added: " + supResp.getName(),
                req.getRequestedByUserId(), null, req.getShopId(), "SUPPLIER", supResp.getId(), "system");
        return supResp;
    }

    public List<SupplierResponse> getByShop(Long shopId) {
        return supplierRepository.findByShopIdAndActiveTrue(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<SupplierResponse> getSuppliersWithPendingBalance(Long shopId) {
        return supplierRepository.findSuppliersWithPendingBalance(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public SupplierResponse getById(Long id) { return toResponse(findById(id)); }

    public SupplierResponse updateSupplier(Long id, SupplierRequest req) {
        log.info("updateSupplier: id={}", id);
        User requester = roleGuard.requireAdmin(req.getRequestedByUserId());
        Supplier s = findById(id);
        roleGuard.requireSameShop(requester, s.getShop().getId());
        s.setName(req.getName()); s.setPhone(req.getPhone()); s.setEmail(req.getEmail());
        s.setAddress(req.getAddress()); s.setGstNumber(req.getGstNumber());
        return toResponse(supplierRepository.save(s));
    }

    public Supplier findById(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found: " + id));
    }

    SupplierResponse toResponse(Supplier s) {
        return SupplierResponse.builder()
                .id(s.getId()).name(s.getName()).phone(s.getPhone()).email(s.getEmail())
                .address(s.getAddress()).gstNumber(s.getGstNumber())
                .outstandingBalance(s.getOutstandingBalance())
                .shopId(s.getShop().getId()).active(s.isActive()).createdAt(s.getCreatedAt()).build();
    }
}
