package com.example.ecommerce.product.config;

import com.example.ecommerce.product.model.Product;
import com.example.ecommerce.product.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** Seeds a few products so the system is usable right after startup. SKUs match inventory-service's seed data. */
@Component
public class SampleDataLoader implements CommandLineRunner {

    private final ProductRepository repository;

    public SampleDataLoader(ProductRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        repository.saveAll(List.of(
                new Product("IPHONE-15", "iPhone 15", "128 GB, black", new BigDecimal("79999.00")),
                new Product("PIXEL-9", "Pixel 9", "256 GB, obsidian", new BigDecimal("74999.00")),
                new Product("AIRPODS-PRO", "AirPods Pro", "2nd generation", new BigDecimal("24900.00")),
                new Product("USB-C-CABLE", "USB-C Cable", "1 m braided", new BigDecimal("499.00"))));
    }
}
