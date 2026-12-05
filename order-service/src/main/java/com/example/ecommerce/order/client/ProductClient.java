package com.example.ecommerce.order.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.math.BigDecimal;

/** Resolved through Eureka by service name; no hard-coded host or port. */
@FeignClient(name = "product-service")
public interface ProductClient {

    @GetMapping("/api/products/sku/{skuCode}")
    ProductDto getBySku(@PathVariable("skuCode") String skuCode);

    record ProductDto(Long id, String skuCode, String name, BigDecimal price) {
    }
}
