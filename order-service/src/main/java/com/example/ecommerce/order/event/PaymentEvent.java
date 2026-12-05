package com.example.ecommerce.order.event;

import java.math.BigDecimal;

/** Consumed from the "payment-events" topic. Mirrors payment-service's PaymentEvent (services share JSON, not classes). */
public record PaymentEvent(Type type, Long paymentId, Long orderId, BigDecimal amount, String transactionRef) {

    public enum Type { PAYMENT_COMPLETED }
}
