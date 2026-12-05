package com.example.ecommerce.order.event;

import java.math.BigDecimal;

/** Published to the "order-events" topic and consumed by payment-service. */
public record OrderEvent(Type type, Long orderId, String orderNumber, BigDecimal amount) {

    public enum Type { ORDER_PLACED, ORDER_CANCELLED }
}
