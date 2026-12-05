package com.example.ecommerce.payment.gateway;

public record ChargeResult(boolean approved, String transactionRef, String declineReason,
                           String cardBrand, String cardLast4) {

    public static ChargeResult approved(String transactionRef, String brand, String last4) {
        return new ChargeResult(true, transactionRef, null, brand, last4);
    }

    public static ChargeResult declined(String reason, String brand, String last4) {
        return new ChargeResult(false, null, reason, brand, last4);
    }
}
