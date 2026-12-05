package com.example.ecommerce.inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record StockRequest(@NotEmpty List<@Valid StockItem> items) {
}
