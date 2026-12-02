package com.example.shop.catalog.dto;

import com.example.shop.catalog.model.Category;
import com.example.shop.catalog.model.Product;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public final class Dtos {
    private Dtos() {}

    public record CategoryRequest(@NotBlank String categoryName, boolean active) {}

    public record CategoryResponse(Integer categoryId, String categoryName, boolean active) {
        public static CategoryResponse of(Category c) {
            return new CategoryResponse(c.getCategoryId(), c.getCategoryName(), c.isActive());
        }
    }

    public record ProductRequest(
            @NotBlank String productName,
            String description,
            @NotNull @DecimalMin("0.0") BigDecimal price,
            @Min(0) int stock,
            Integer categoryId,
            Boolean popular) {}

    public record ProductResponse(Integer productId, String productName, String description,
                                  BigDecimal price, int stock, Integer categoryId, boolean popular) {
        public static ProductResponse of(Product p) {
            return new ProductResponse(p.getProductId(), p.getProductName(), p.getDescription(), p.getPrice(),
                    p.getStock(), p.getCategory() == null ? null : p.getCategory().getCategoryId(),
                    Boolean.TRUE.equals(p.getPopular()));
        }
    }
}
