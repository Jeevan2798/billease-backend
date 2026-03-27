package com.shop.billing.service;

import com.shop.billing.dto.request.ShopRequest;
import com.shop.billing.dto.response.ShopResponse;
import com.shop.billing.entity.Shop;
import com.shop.billing.entity.User;
import com.shop.billing.exception.ResourceNotFoundException;
import com.shop.billing.repository.ShopRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShopService {

    private final ShopRepository shopRepository;
    private final RoleGuard      roleGuard;

    public ShopResponse createShop(ShopRequest request) {
        // Creating a shop is admin-only
        roleGuard.requireAdmin(request.getRequestedByUserId());

        Shop shop = Shop.builder()
                .name(request.getName())
                .address(request.getAddress())
                .gstNumber(request.getGstNumber())
                .phone(request.getPhone())
                .build();
        return toResponse(shopRepository.save(shop));
    }

    public List<ShopResponse> getAllShops() {
        return shopRepository.findAll().stream()
                .map(this::toResponse).collect(Collectors.toList());
    }

    public ShopResponse getShopById(Long id) {
        return toResponse(findById(id));
    }

    public ShopResponse updateShop(Long id, ShopRequest request) {
        // Updating shop details is admin-only
        User requester = roleGuard.requireAdmin(request.getRequestedByUserId());

        // Admin can only update their own shop
        roleGuard.requireSameShop(requester, id);

        Shop shop = findById(id);
        shop.setName(request.getName());
        shop.setAddress(request.getAddress());
        shop.setGstNumber(request.getGstNumber());
        shop.setPhone(request.getPhone());
        return toResponse(shopRepository.save(shop));
    }

    public Shop findById(Long id) {
        return shopRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Shop not found with id: " + id));
    }

    private ShopResponse toResponse(Shop shop) {
        return ShopResponse.builder()
                .id(shop.getId())
                .name(shop.getName())
                .address(shop.getAddress())
                .gstNumber(shop.getGstNumber())
                .phone(shop.getPhone())
                .build();
    }

    public List<String> getActiveShopNames() {
        return shopRepository.findByActiveTrue().stream()
                .map(com.shop.billing.entity.Shop::getName)
                .sorted()
                .collect(Collectors.toList());
    }
}
