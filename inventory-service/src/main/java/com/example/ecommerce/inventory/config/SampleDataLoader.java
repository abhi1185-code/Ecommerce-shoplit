package com.example.ecommerce.inventory.config;

import com.example.ecommerce.inventory.model.InventoryItem;
import com.example.ecommerce.inventory.repository.InventoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/** Seeds stock for the SKUs that product-service seeds. AIRPODS-PRO starts out of stock on purpose. */
@Component
public class SampleDataLoader implements CommandLineRunner {

    private final InventoryRepository repository;

    public SampleDataLoader(InventoryRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        repository.saveAll(List.of(
                new InventoryItem("IPHONE-15", 10),
                new InventoryItem("PIXEL-9", 5),
                new InventoryItem("AIRPODS-PRO", 0),
                new InventoryItem("USB-C-CABLE", 100)));
    }
}
