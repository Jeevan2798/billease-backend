package com.shop.billing.configuration;

import com.shop.billing.entity.*;
import com.shop.billing.enums.UserRole;
import com.shop.billing.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements ApplicationRunner {

    private final UserRepository            userRepository;
    private final ShopRepository            shopRepository;
    private final ExpenseCategoryRepository expenseCategoryRepository;
    private final BCryptPasswordEncoder     passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        // ── Remove legacy admin/admin123 if it still exists (migration cleanup) ──
        userRepository.findByUsername("admin").ifPresent(oldAdmin -> {
            userRepository.delete(oldAdmin);
            log.info("🧹 Removed legacy 'admin' user (replaced by superadmin)");
        });

        // ── Seed SUPER_ADMIN — no shop affiliation ────────────────────────────
        if (!userRepository.existsByUsername("superadmin")) {
            User superAdmin = User.builder()
                    .name("Super Admin")
                    .username("superadmin")
                    .password(passwordEncoder.encode("Superadmin@123"))
                    .role(UserRole.SUPER_ADMIN)
                    .shop(null)
                    .active(true)
                    .build();
            userRepository.save(superAdmin);
            log.info("✅ Super admin seeded — username: superadmin (password not logged for security)");
            log.warn("⚠️  IMPORTANT: Change superadmin password immediately after first login!");
        }

        // ── Seed default expense categories for any existing shops ────────────
        shopRepository.findAll().forEach(shop -> {
            if (expenseCategoryRepository.findByShopIdAndActiveTrue(shop.getId()).isEmpty()) {
                List.of(
                    ExpenseCategory.builder().name("Employee Salary").description("Monthly or daily wages")
                        .color("#6366f1").shop(shop).active(true).build(),
                    ExpenseCategory.builder().name("Transport").description("Fuel, delivery, travel")
                        .color("#f59e0b").shop(shop).active(true).build(),
                    ExpenseCategory.builder().name("Food & Tea").description("Tea, snacks, meals for staff")
                        .color("#10b981").shop(shop).active(true).build(),
                    ExpenseCategory.builder().name("Rent & Utilities").description("Rent, electricity, water")
                        .color("#3b82f6").shop(shop).active(true).build(),
                    ExpenseCategory.builder().name("Miscellaneous").description("Other shop expenses")
                        .color("#8b5cf6").shop(shop).active(true).build()
                ).forEach(expenseCategoryRepository::save);
                log.info("✅ Default expense categories seeded for shop: {}", shop.getName());
            }
        });
    }
}
