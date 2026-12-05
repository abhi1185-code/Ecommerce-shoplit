package com.example.ecommerce.order.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(name = "inventory-service")
public interface InventoryClient {

    /** All-or-nothing; inventory-service answers 409 if any line is short. */
    @PostMapping("/api/inventory/reserve")
    void reserve(@RequestBody StockRequest request);

    @PostMapping("/api/inventory/release")
    void release(@RequestBody StockRequest request);

    record StockItem(String skuCode, int quantity) {
    }

    record StockRequest(List<StockItem> items) {
    }
}
