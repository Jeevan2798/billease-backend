package com.shop.billing.service;

import com.shop.billing.dto.request.ProductRequest;
import com.shop.billing.dto.response.ProductResponse;
import com.shop.billing.entity.Product;
import com.shop.billing.entity.Shop;
import com.shop.billing.entity.User;
import com.shop.billing.exception.ResourceNotFoundException;
import com.shop.billing.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ShopService       shopService;
    private final RoleGuard         roleGuard;
    private final AuditLogService   auditLogService;

    public ProductResponse createProduct(ProductRequest request) {
        log.info("createProduct: shopId={} name={}", request.getShopId(), request.getName());
        // ── Role check: only ADMIN can add products ──────────────────────────
        User requester = roleGuard.requireAdmin(request.getPerformedByUserId());
        roleGuard.requireSameShop(requester, request.getShopId());

        Shop shop = shopService.findById(request.getShopId());
        Product product = Product.builder()
                .name(request.getName())
                .category(request.getCategory())
                .price(request.getPrice())
                .stockQuantity(request.getStockQuantity())
                .unit(request.getUnit())
                .lowStockThreshold(request.getLowStockThreshold())
                .shop(shop)
                .createdBy(requester)
                .active(true)
                .build();
        ProductResponse pResp = toResponse(productRepository.save(product));
        auditLogService.log("PRODUCT_CREATE",
                "Product created: " + pResp.getName(),
                request.getPerformedByUserId(), null, request.getShopId(), "PRODUCT", pResp.getId(), "system");
        return pResp;
    }

    public List<ProductResponse> getProductsByShop(Long shopId) {
        shopService.findById(shopId);
        return productRepository.findByShopIdAndActiveTrue(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<ProductResponse> getProductsByCategory(Long shopId, String category) {
        return productRepository.findByShopIdAndCategoryAndActiveTrue(shopId, category)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<ProductResponse> getLowStockProducts(Long shopId) {
        shopService.findById(shopId);
        return productRepository.findLowStockProducts(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<String> getCategoriesByShop(Long shopId) {
        return productRepository.findDistinctCategoriesByShopId(shopId);
    }

    public ProductResponse getProductById(Long id) {
        return toResponse(findById(id));
    }

    public ProductResponse updateProduct(Long id, ProductRequest request) {
        log.info("updateProduct: id={}", id);
        // ── Role check: only ADMIN can edit products ─────────────────────────
        User requester = roleGuard.requireAdmin(request.getPerformedByUserId());

        Product product = findById(id);
        roleGuard.requireSameShop(requester, product.getShop().getId());

        product.setName(request.getName());
        product.setCategory(request.getCategory());
        product.setPrice(request.getPrice());
        product.setUnit(request.getUnit());
        product.setLowStockThreshold(request.getLowStockThreshold());
        product.setUpdatedBy(requester);
        return toResponse(productRepository.save(product));
    }

    public ProductResponse deactivateProduct(Long id, Long requestedByUserId) {
        // ── Role check: only ADMIN can remove products ───────────────────────
        User requester = roleGuard.requireAdmin(requestedByUserId);

        Product product = findById(id);
        roleGuard.requireSameShop(requester, product.getShop().getId());

        product.setActive(false);
        return toResponse(productRepository.save(product));
    }

    public Product findById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product not found with id: " + id));
    }

    public ProductResponse toResponse(Product product) {
        boolean lowStock = product.getStockQuantity()
                .compareTo(product.getLowStockThreshold()) <= 0;
        return ProductResponse.builder()
                .id(product.getId())
                .name(product.getName())
                .category(product.getCategory())
                .price(product.getPrice())
                .stockQuantity(product.getStockQuantity())
                .unit(product.getUnit())
                .lowStockThreshold(product.getLowStockThreshold())
                .lowStock(lowStock)
                .shopId(product.getShop().getId())
                .active(product.isActive())
                .createdAt(product.getCreatedAt())
                .updatedAt(product.getUpdatedAt())
                .build();
    }
}
