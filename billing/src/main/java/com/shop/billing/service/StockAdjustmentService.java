package com.shop.billing.service;

import com.shop.billing.dto.request.StockAdjustmentRequest;
import com.shop.billing.dto.response.StockAdjustmentResponse;
import com.shop.billing.entity.*;
import com.shop.billing.enums.StockAdjustmentType;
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
public class StockAdjustmentService {

    private final StockAdjustmentRepository adjustmentRepository;
    private final ProductRepository         productRepository;
    private final ShopService               shopService;
    private final RoleGuard                 roleGuard;
    private final AuditLogService           auditLogService;

    @Transactional
    public StockAdjustmentResponse adjust(StockAdjustmentRequest req) {
        log.info("stockAdjust: productId={} type={} qty={} shopId={}", req.getProductId(), req.getAdjustmentType(), req.getQuantity(), req.getShopId());
        User requester = roleGuard.requireAdmin(req.getRequestedByUserId());
        Shop shop = shopService.findById(req.getShopId());
        roleGuard.requireSameShop(requester, shop.getId());

        Product product = productRepository.findByIdForUpdate(req.getProductId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + req.getProductId()));

        BigDecimal before = product.getStockQuantity();
        BigDecimal after;

        if (req.getAdjustmentType() == StockAdjustmentType.ADD) {
            after = before.add(req.getQuantity());
        } else {
            after = before.subtract(req.getQuantity());
            if (after.compareTo(BigDecimal.ZERO) < 0)
                throw new BusinessException("Cannot deduct " + req.getQuantity()
                        + " from stock. Current stock: " + before);
        }

        product.setStockQuantity(after);
        productRepository.save(product);

        StockAdjustment adj = StockAdjustment.builder()
                .product(product).shop(shop).quantity(req.getQuantity())
                .adjustmentType(req.getAdjustmentType()).reason(req.getReason())
                .stockBefore(before).stockAfter(after).createdBy(requester).build();

        StockAdjustmentResponse adjResp = toResponse(adjustmentRepository.save(adj));
        auditLogService.log("STOCK_ADJUST",
                "Stock adjusted: product=" + product.getName()
                        + " type=" + req.getAdjustmentType() + " qty=" + req.getQuantity(),
                req.getRequestedByUserId(), null, shop.getId(), "PRODUCT", product.getId(), "system");
        return adjResp;
    }

    public List<StockAdjustmentResponse> getByShop(Long shopId) {
        return adjustmentRepository.findByShopIdOrderByCreatedAtDesc(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<StockAdjustmentResponse> getByProduct(Long productId) {
        return adjustmentRepository.findByProductIdOrderByCreatedAtDesc(productId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    StockAdjustmentResponse toResponse(StockAdjustment a) {
        return StockAdjustmentResponse.builder()
                .id(a.getId()).productId(a.getProduct().getId()).productName(a.getProduct().getName())
                .shopId(a.getShop().getId()).quantity(a.getQuantity())
                .adjustmentType(a.getAdjustmentType()).reason(a.getReason())
                .stockBefore(a.getStockBefore()).stockAfter(a.getStockAfter())
                .createdByName(a.getCreatedBy() != null ? a.getCreatedBy().getName() : null)
                .createdAt(a.getCreatedAt()).build();
    }
}
