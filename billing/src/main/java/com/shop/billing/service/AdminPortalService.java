package com.shop.billing.service;

import com.shop.billing.dto.request.CreateShopWithAdminRequest;
import com.shop.billing.dto.request.UserRequest;
import com.shop.billing.entity.ExpenseCategory;
import com.shop.billing.dto.response.*;
import com.shop.billing.entity.*;
import com.shop.billing.enums.UserRole;
import com.shop.billing.exception.*;
import com.shop.billing.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminPortalService {

    private final ShopRepository             shopRepository;
    private final UserRepository             userRepository;
    private final ExpenseCategoryRepository  expenseCategoryRepository;
    private final RoleGuard                  roleGuard;
    private final BCryptPasswordEncoder      passwordEncoder;
    private final AuditLogService           auditLogService;

    // ── Dashboard stats ───────────────────────────────────────────────────────
    public AdminPortalStatsResponse getStats(Long requestedByUserId) {
        roleGuard.requireSuperAdmin(requestedByUserId);

        List<Shop> shops = shopRepository.findAll();
        List<User> users = userRepository.findAll();

        List<ShopWithAdminResponse> shopDetails = shops.stream()
                .map(this::toShopResponse)
                .collect(Collectors.toList());

        return AdminPortalStatsResponse.builder()
                .totalShops(shops.size())
                .activeShops(shops.stream().filter(Shop::isActive).count())
                .totalUsers(users.stream().filter(u -> u.getRole() != UserRole.SUPER_ADMIN).count())
                .activeUsers(users.stream().filter(u -> u.isActive() && u.getRole() != UserRole.SUPER_ADMIN).count())
                .shops(shopDetails)
                .build();
    }

    // ── Shop management ───────────────────────────────────────────────────────
    @Transactional
    public ShopWithAdminResponse createShopWithAdmin(CreateShopWithAdminRequest req) {
        log.info("createShopWithAdmin: shopName={} adminUsername={}", req.getShopName(), req.getAdminUsername());
        roleGuard.requireSuperAdmin(req.getRequestedByUserId());

        if (userRepository.existsByUsername(req.getAdminUsername()))
            throw new BusinessException("Username '" + req.getAdminUsername() + "' is already taken. Please choose a different username.");

        // Validate unique GST number
        if (req.getShopGstNumber() != null && !req.getShopGstNumber().isBlank()) {
            if (shopRepository.existsByGstNumberAndGstNumberIsNotNull(req.getShopGstNumber()))
                throw new BusinessException("A shop with GST number '" + req.getShopGstNumber() + "' already exists.");
        }

        // Create shop
        Shop shop = Shop.builder()
                .name(req.getShopName())
                .address(req.getShopAddress())
                .phone(req.getShopPhone())
                .gstNumber(req.getShopGstNumber() != null ? req.getShopGstNumber() : "")
                .active(true)
                .build();
        shop = shopRepository.save(shop);

        // Create shop admin
        User admin = User.builder()
                .name(req.getAdminName())
                .username(req.getAdminUsername())
                .password(passwordEncoder.encode(req.getAdminPassword()))
                .role(UserRole.ADMIN)
                .shop(shop)
                .active(true)
                .build();
        admin = userRepository.save(admin);

        // Seed default expense categories for the new shop
        seedDefaultCategories(shop);

        auditLogService.log("SHOP_CREATE",
                "Shop created: " + shop.getName() + " with admin: " + admin.getUsername(),
                req.getRequestedByUserId(), "superadmin", null, "SHOP", shop.getId(), "system");
        return toShopResponseWithAdmin(shop, admin);
    }

    public List<ShopWithAdminResponse> getAllShops(Long requestedByUserId) {
        roleGuard.requireSuperAdmin(requestedByUserId);
        return shopRepository.findAll().stream()
                .map(this::toShopResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public ShopWithAdminResponse toggleShopStatus(Long shopId, boolean active, Long requestedByUserId) {
        roleGuard.requireSuperAdmin(requestedByUserId);
        Shop shop = shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found: " + shopId));
        shop.setActive(active);
        shop = shopRepository.save(shop);
        // Deactivate all users if shop is deactivated
        if (!active) {
            userRepository.findByShopIdAndActiveTrue(shop.getId())
                    .forEach(u -> { u.setActive(false); userRepository.save(u); });
        }
        return toShopResponse(shop);
    }

    // ── User management for a shop ────────────────────────────────────────────
    public List<UserResponse> getUsersForShop(Long shopId, Long requestedByUserId) {
        roleGuard.requireSuperAdmin(requestedByUserId);
        return userRepository.findByShopId(shopId).stream()
                .map(this::toUserResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public UserResponse createUserForShop(UserRequest req, Long requestedByUserId) {
        roleGuard.requireSuperAdmin(requestedByUserId);
        Shop shop = shopRepository.findById(req.getShopId())
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found: " + req.getShopId()));
        if (userRepository.existsByUsernameAndShopId(req.getUsername(), shop.getId()))
            throw new BusinessException("Username '" + req.getUsername() + "' already exists in this shop. Please choose a different username.");
        User user = User.builder()
                .name(req.getName()).username(req.getUsername()).password(passwordEncoder.encode(req.getPassword()))
                .role(UserRole.valueOf(req.getRole() != null ? req.getRole() : "STAFF")).shop(shop).active(true).build();
        return toUserResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse toggleUserStatus(Long userId, boolean active, Long requestedByUserId) {
        roleGuard.requireSuperAdmin(requestedByUserId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        user.setActive(active);
        return toUserResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse resetPassword(Long userId, String newPassword, Long requestedByUserId) {
        log.info("resetPassword: targetUserId={} requestedBy={}", userId, requestedByUserId);
        roleGuard.requireSuperAdmin(requestedByUserId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        user.setPassword(passwordEncoder.encode(newPassword));
        UserResponse result = toUserResponse(userRepository.save(user));
        auditLogService.log("PASSWORD_RESET",
                "Password reset for user: " + user.getUsername(),
                requestedByUserId, "superadmin", null, "USER", userId, "system");
        return result;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private ShopWithAdminResponse toShopResponse(Shop shop) {
        User admin = userRepository.findByShopIdAndRole(shop.getId(), UserRole.ADMIN).stream()
                .findFirst().orElse(null);
        return toShopResponseWithAdmin(shop, admin);
    }

    private ShopWithAdminResponse toShopResponseWithAdmin(Shop shop, User admin) {
        return ShopWithAdminResponse.builder()
                .shopId(shop.getId()).shopName(shop.getName())
                .shopAddress(shop.getAddress()).shopPhone(shop.getPhone())
                .shopGstNumber(shop.getGstNumber()).shopActive(shop.isActive())
                .adminUserId(admin != null ? admin.getId() : null)
                .adminUsername(admin != null ? admin.getUsername() : null)
                .adminName(admin != null ? admin.getName() : null)
                .createdAt(shop.getCreatedAt())
                .build();
    }

    private void seedDefaultCategories(Shop shop) {
        java.util.List.of(
            ExpenseCategory.builder().name("Employee Salary").description("Monthly or daily wages").color("#6366f1").shop(shop).active(true).build(),
            ExpenseCategory.builder().name("Transport").description("Fuel, delivery, travel").color("#f59e0b").shop(shop).active(true).build(),
            ExpenseCategory.builder().name("Food & Tea").description("Tea, snacks, meals for staff").color("#10b981").shop(shop).active(true).build(),
            ExpenseCategory.builder().name("Rent & Utilities").description("Rent, electricity, water").color("#3b82f6").shop(shop).active(true).build(),
            ExpenseCategory.builder().name("Miscellaneous").description("Other shop expenses").color("#8b5cf6").shop(shop).active(true).build()
        ).forEach(expenseCategoryRepository::save);
    }

    private UserResponse toUserResponse(User u) {
        return UserResponse.builder()
                .id(u.getId()).name(u.getName()).username(u.getUsername())
                .role(u.getRole())
                .shopId(u.getShop() != null ? u.getShop().getId() : null)
                .shopName(u.getShop() != null ? u.getShop().getName() : null)
                .active(u.isActive()).build();
    }
}
