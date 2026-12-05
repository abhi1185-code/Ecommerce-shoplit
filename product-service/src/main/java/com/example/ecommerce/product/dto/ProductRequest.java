package com.example.ecommerce.product.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank String skuCode,
        @NotBlank String name,
        String description,
        @NotNull @DecimalMin(value = "0.01") BigDecimal price,
        @Size(max = 100) String category,
        @Size(max = 500) String imageUrl) {

    public static final String DEFAULT_CATEGORY = "General";

    /** Category is optional in requests; products without one land in "General". */
    public String categoryOrDefault() {
        return category == null || category.isBlank() ? DEFAULT_CATEGORY : category.trim();
    }
}
