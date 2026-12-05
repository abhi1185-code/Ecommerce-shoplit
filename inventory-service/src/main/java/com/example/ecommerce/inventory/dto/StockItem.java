package com.example.ecommerce.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/** A SKU and a quantity: used both for reservation requests and for stock responses. */
public record StockItem(@NotBlank String skuCode, @Min(1) int quantity) {
}
