package com.example.ecommerce.inventory.config;

import com.example.ecommerce.inventory.model.InventoryItem;
import com.example.ecommerce.inventory.repository.InventoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds stock for the SKUs that product-service seeds. AIRPODS-PRO and SHOES-GOLDEN start out of stock and
 * GOWN-BLACK low on stock on purpose, to show those states in the shop.
 */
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
                new InventoryItem("USB-C-CABLE", 100),
                // Apparel
                new InventoryItem("SHIRT-CHECK-BLUE", 25),
                new InventoryItem("SHIRT-PLAID", 18),
                new InventoryItem("SHIRT-SHORT-SLEEVE", 40),
                new InventoryItem("SHIRT-MEN-CHECK", 22),
                new InventoryItem("FROCK-BLUE", 15),
                new InventoryItem("DRESS-TARTAN", 12),
                new InventoryItem("DRESS-GRAY", 9),
                new InventoryItem("DRESS-PEA", 14),
                new InventoryItem("GOWN-BLACK", 2),
                new InventoryItem("SNEAKERS-OW-RED", 8),
                new InventoryItem("SHOES-RED", 11),
                new InventoryItem("SHOES-GOLDEN", 0)));
    }
}
