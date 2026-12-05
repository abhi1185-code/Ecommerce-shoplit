package com.example.ecommerce.payment.dto;

import com.example.ecommerce.payment.model.Payment;
import com.example.ecommerce.payment.model.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        Long id,
        Long orderId,
        String orderNumber,
        BigDecimal amount,
        PaymentStatus status,
        String transactionRef,
        String cardBrand,
        String cardLast4,
        String lastFailureReason,
        int attempts,
        Instant updatedAt) {

    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getOrderId(), p.getOrderNumber(), p.getAmount(), p.getStatus(),
                p.getTransactionRef(), p.getCardBrand(), p.getCardLast4(), p.getLastFailureReason(),
                p.getAttempts(), p.getUpdatedAt());
    }
}
