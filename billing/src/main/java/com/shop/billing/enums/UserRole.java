package com.shop.billing.enums;

public enum UserRole {
    SUPER_ADMIN,  // Platform-level admin — manages shops & their admins. No shop affiliation.
    ADMIN,        // Shop-level admin — full control within their own shop.
    STAFF         // Shop employee — billing and customer service only.
}
