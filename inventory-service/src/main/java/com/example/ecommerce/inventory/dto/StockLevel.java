package com.example.ecommerce.inventory.dto;

import com.example.ecommerce.inventory.model.InventoryItem;
import jakarta.validation.constraints.Min;

public record StockLevel(String skuCode, @Min(0) int quantity) {

    public static StockLevel from(InventoryItem item) {
        return new StockLevel(item.getSkuCode(), item.getQuantity());
    }
}
