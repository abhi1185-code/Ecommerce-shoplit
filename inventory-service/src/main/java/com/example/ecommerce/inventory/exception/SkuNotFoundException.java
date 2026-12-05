package com.example.ecommerce.inventory.exception;

public class SkuNotFoundException extends RuntimeException {

    public SkuNotFoundException(String skuCode) {
        super("No inventory record for SKU " + skuCode);
    }
}
