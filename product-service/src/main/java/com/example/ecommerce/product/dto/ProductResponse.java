package com.example.ecommerce.product.dto;

import com.example.ecommerce.product.model.Product;

import java.math.BigDecimal;

public record ProductResponse(Long id, String skuCode, String name, String description, BigDecimal price,
                              String category, String imageUrl) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getSkuCode(), p.getName(), p.getDescription(), p.getPrice(),
                p.getCategory(), p.getImageUrl());
    }
}
