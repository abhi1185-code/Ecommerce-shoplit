package com.example.ecommerce.order.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;

/** One line of an order. Name and unit price are copied at order time so later price changes don't rewrite history. */
@Embeddable
public class OrderLine {

    @Column(nullable = false)
    private String skuCode;

    @Column(nullable = false)
    private String productName;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private int quantity;

    protected OrderLine() {
        // for JPA
    }

    public OrderLine(String skuCode, String productName, BigDecimal unitPrice, int quantity) {
        this.skuCode = skuCode;
        this.productName = productName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public BigDecimal lineTotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public String getSkuCode() { return skuCode; }
    public String getProductName() { return productName; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
}
