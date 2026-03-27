package com.shop.billing.service;

import com.shop.billing.dto.request.UserRequest;
import com.shop.billing.dto.response.UserResponse;
import com.shop.billing.entity.Shop;
import com.shop.billing.entity.User;
import com.shop.billing.exception.BusinessException;
import com.shop.billing.exception.ResourceNotFoundException;
import com.shop.billing.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository        userRepository;
    private final ShopService           shopService;
    private final RoleGuard             roleGuard;
    private final BCryptPasswordEncoder passwordEncoder;
    private final AuditLogService       auditLogService;

    public UserResponse createUser(UserRequest request) {
        // ── Role check: only ADMIN can create users ─────────────────────────
        User requester = roleGuard.requireAdmin(request.getRequestedByUserId());

        // Requester must belong to the target shop
        roleGuard.requireSameShop(requester, request.getShopId());

        if (userRepository.existsByUsernameAndShopId(request.getUsername(), request.getShopId())) {
            throw new BusinessException("Username '" + request.getUsername() + "' already exists in this shop. Please choose a different username.");
        }

        Shop shop = shopService.findById(request.getShopId());
        User user = User.builder()
                .name(request.getName())
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(com.shop.billing.enums.UserRole.valueOf(request.getRole() != null ? request.getRole() : "STAFF"))
                .shop(shop)
                .active(true)
                .build();
        User saved = userRepository.save(user);
        auditLogService.logFromUser("USER_CREATE",
                "User created: " + saved.getUsername() + " role=" + saved.getRole(),
                requester, "USER", saved.getId(), "system");
        return toResponse(saved);
    }

    public List<UserResponse> getUsersByShop(Long shopId) {
        shopService.findById(shopId);
        return userRepository.findByShopIdAndActiveTrue(shopId)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public UserResponse getUserById(Long id) {
        return toResponse(findById(id));
    }

    public UserResponse deactivateUser(Long targetUserId, Long requestedByUserId) {
        log.info("deactivateUser: targetId={}", targetUserId);
        // ── Role check: only ADMIN can deactivate users ─────────────────────
        User requester = roleGuard.requireAdmin(requestedByUserId);

        User target = findById(targetUserId);

        // Cannot deactivate yourself
        roleGuard.requireNotSelf(requestedByUserId, targetUserId);

        // Cannot deactivate users from a different shop
        roleGuard.requireSameShop(requester, target.getShop().getId());

        target.setActive(false);
        return toResponse(userRepository.save(target));
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with id: " + id));
    }

    private UserResponse toResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .username(user.getUsername())
                .role(user.getRole())
                .shopId(user.getShop().getId())
                .shopName(user.getShop().getName())
                .active(user.isActive())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
