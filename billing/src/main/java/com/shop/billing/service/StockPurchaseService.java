package com.shop.billing.service;

import com.shop.billing.dto.request.StockPurchaseRequest;
import com.shop.billing.dto.response.StockPurchaseResponse;
import com.shop.billing.entity.Product;
import com.shop.billing.entity.Shop;
import com.shop.billing.entity.User;
import com.shop.billing.exception.BusinessException;
import com.shop.billing.repository.ProductRepository;
import com.shop.billing.repository.StockPurchaseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockPurchaseService {

    private final StockPurchaseRepository stockPurchaseRepository;
    private final ProductRepository       productRepository;
    private final ProductService          productService;
    private final ShopService             shopService;
    private final RoleGuard               roleGuard;

    @Transactional
    public StockPurchaseResponse recordPurchase(StockPurchaseRequest request) {
        // ── Role check: only ADMIN can record stock purchases ────────────────
        User requester = roleGuard.requireAdmin(request.getPerformedByUserId());

        Shop shop = shopService.findById(request.getShopId());
        roleGuard.requireSameShop(requester, shop.getId());

        Product product = productRepository.findByIdForUpdate(request.getProductId())
                .orElseThrow(() -> new com.shop.billing.exception.ResourceNotFoundException(
                        "Product not found with id: " + request.getProductId()));

        if (!product.getShop().getId().equals(shop.getId())) {
            throw new BusinessException("Product does not belong to this shop");
        }

        product.setStockQuantity(
                product.getStockQuantity().add(request.getQuantity()));
        productRepository.save(product);

        var purchase = com.shop.billing.entity.StockPurchase.builder()
                .product(product)
                .shop(shop)
                .quantity(request.getQuantity())
                .purchasePricePerUnit(request.getPurchasePricePerUnit())
                .supplierName(request.getSupplierName())
                .notes(request.getNotes())
                .createdBy(requester)
                .build();

        return toResponse(stockPurchaseRepository.save(purchase));
    }

    public List<StockPurchaseResponse> getPurchasesByShop(Long shopId) {
        shopService.findById(shopId);
        return stockPurchaseRepository.findByShopIdOrderByCreatedAtDesc(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<StockPurchaseResponse> getPurchasesByProduct(Long productId) {
        productService.findById(productId);
        return stockPurchaseRepository.findByProductIdOrderByCreatedAtDesc(productId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    private StockPurchaseResponse toResponse(
            com.shop.billing.entity.StockPurchase purchase) {
        return StockPurchaseResponse.builder()
                .id(purchase.getId())
                .productId(purchase.getProduct().getId())
                .productName(purchase.getProduct().getName())
                .unit(purchase.getProduct().getUnit().name())
                .quantity(purchase.getQuantity())
                .purchasePricePerUnit(purchase.getPurchasePricePerUnit())
                .supplierName(purchase.getSupplierName())
                .notes(purchase.getNotes())
                .createdAt(purchase.getCreatedAt())
                .build();
    }
}
