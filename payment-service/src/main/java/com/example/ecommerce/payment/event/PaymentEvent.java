package com.example.ecommerce.payment.event;

import java.math.BigDecimal;

/** Published to the "payment-events" topic and consumed by order-service. */
public record PaymentEvent(Type type, Long paymentId, Long orderId, BigDecimal amount, String transactionRef) {

    public enum Type { PAYMENT_COMPLETED }
}
