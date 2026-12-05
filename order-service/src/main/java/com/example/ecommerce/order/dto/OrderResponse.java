package com.example.ecommerce.order.dto;

import com.example.ecommerce.order.model.Order;
import com.example.ecommerce.order.model.OrderLine;
import com.example.ecommerce.order.model.OrderStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        String orderNumber,
        OrderStatus status,
        BigDecimal totalAmount,
        String customerName,
        String customerEmail,
        String shippingAddress,
        String paymentReference,
        Instant createdAt,
        List<Line> lines) {

    public record Line(String skuCode, String productName, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {
        static Line from(OrderLine l) {
            return new Line(l.getSkuCode(), l.getProductName(), l.getUnitPrice(), l.getQuantity(), l.lineTotal());
        }
    }

    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getId(), o.getOrderNumber(), o.getStatus(), o.getTotalAmount(),
                o.getCustomerName(), o.getCustomerEmail(), o.getShippingAddress(), o.getPaymentReference(),
                o.getCreatedAt(), o.getLines().stream().map(Line::from).toList());
    }
}
