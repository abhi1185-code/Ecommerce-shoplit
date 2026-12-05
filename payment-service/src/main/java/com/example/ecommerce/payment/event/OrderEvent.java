package com.example.ecommerce.payment.event;

import java.math.BigDecimal;

/** Consumed from the "order-events" topic. Mirrors order-service's OrderEvent (services share JSON, not classes). */
public record OrderEvent(Type type, Long orderId, String orderNumber, BigDecimal amount) {

    public enum Type { ORDER_PLACED, ORDER_CANCELLED }
}
