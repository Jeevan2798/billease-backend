package com.shop.billing.dto.response;
import lombok.*; 
@Data @Builder public class ExpenseCategoryResponse {
    private Long id; private String name; private String description;
    private String color; private Long shopId; private boolean active;
}
