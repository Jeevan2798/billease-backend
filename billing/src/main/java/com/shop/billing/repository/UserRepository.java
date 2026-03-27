package com.shop.billing.repository;

import com.shop.billing.entity.User;
import com.shop.billing.enums.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    /** Username uniqueness scoped to a shop — STAFF/ADMIN usernames only need to be unique per shop */
    boolean existsByUsernameAndShopId(String username, Long shopId);
    boolean existsByUsernameAndShopIdAndIdNot(String username, Long shopId, Long excludeId);
    List<User> findByShopId(Long shopId);
    List<User> findByShopIdAndActiveTrue(Long shopId);
    List<User> findByShopIdAndRole(Long shopId, UserRole role);
}
