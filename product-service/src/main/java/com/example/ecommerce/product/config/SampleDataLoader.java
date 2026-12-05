package com.example.ecommerce.product.config;

import com.example.ecommerce.product.model.Product;
import com.example.ecommerce.product.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Seeds the catalogue so the shop is usable right after startup. SKUs match inventory-service's seed data.
 * Apparel photos live in frontend/public/products/ (from the DummyJSON demo catalogue).
 */
@Component
public class SampleDataLoader implements CommandLineRunner {

    private static final String ELECTRONICS = "Electronics";
    private static final String MENS_WEAR = "Men's Wear";
    private static final String WOMENS_WEAR = "Women's Wear";
    private static final String FOOTWEAR = "Footwear";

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
                // Electronics (no photos: shown with a generated tile)
                product("IPHONE-15", "iPhone 15", "128 GB, black", "79999.00", ELECTRONICS, null),
                product("PIXEL-9", "Pixel 9", "256 GB, obsidian", "74999.00", ELECTRONICS, null),
                product("AIRPODS-PRO", "AirPods Pro", "2nd generation", "24900.00", ELECTRONICS, null),
                product("USB-C-CABLE", "USB-C Cable", "1 m braided", "499.00", ELECTRONICS, null),

                // Men's wear
                product("SHIRT-CHECK-BLUE", "Blue & Black Check Shirt",
                        "Full-sleeve cotton shirt in a blue and black check", "1299.00",
                        MENS_WEAR, "/products/shirt-check-blue.webp"),
                product("SHIRT-PLAID", "Classic Plaid Shirt",
                        "Timeless plaid shirt, easy to dress up or down", "1499.00",
                        MENS_WEAR, "/products/shirt-plaid.webp"),
                product("SHIRT-SHORT-SLEEVE", "Short Sleeve Summer Shirt",
                        "Light, breezy short-sleeve shirt for warm days", "899.00",
                        MENS_WEAR, "/products/shirt-short-sleeve.webp"),
                product("SHIRT-MEN-CHECK", "Men's Check Shirt",
                        "Everyday check shirt with a regular fit", "1199.00",
                        MENS_WEAR, "/products/shirt-men-check.webp"),

                // Women's wear
                product("FROCK-BLUE", "Blue Frock",
                        "Charming blue frock for day outings", "1199.00",
                        WOMENS_WEAR, "/products/frock-blue.webp"),
                product("DRESS-TARTAN", "Tartan Dress",
                        "Classic tartan pattern with a modern cut", "1799.00",
                        WOMENS_WEAR, "/products/dress-tartan.webp"),
                product("DRESS-GRAY", "Gray Dress",
                        "Versatile gray dress for work or evenings", "1599.00",
                        WOMENS_WEAR, "/products/dress-gray.webp"),
                product("DRESS-PEA", "Pea Print Dress",
                        "Comfortable dress with a playful pea print", "2199.00",
                        WOMENS_WEAR, "/products/dress-pea.webp"),
                product("GOWN-BLACK", "Black Evening Gown",
                        "Elegant floor-length gown for special occasions", "5499.00",
                        WOMENS_WEAR, "/products/gown-black.webp"),

                // Footwear
                product("SNEAKERS-OW-RED", "Off-White & Red Sneakers",
                        "Cushioned sports sneakers with red accents", "4999.00",
                        FOOTWEAR, "/products/sneakers-offwhite-red.webp"),
                product("SHOES-RED", "Red Shoes",
                        "Bold red shoes that finish any outfit", "1999.00",
                        FOOTWEAR, "/products/shoes-red.webp"),
                product("SHOES-GOLDEN", "Golden Party Shoes",
                        "Glamorous golden shoes for parties and weddings", "2499.00",
                        FOOTWEAR, "/products/shoes-golden.webp")));
    }

    private static Product product(String sku, String name, String description, String price,
                                   String category, String imageUrl) {
        return new Product(sku, name, description, new BigDecimal(price), category, imageUrl);
    }
}
