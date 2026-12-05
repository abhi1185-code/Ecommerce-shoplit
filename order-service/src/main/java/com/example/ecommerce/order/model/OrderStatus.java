package com.example.ecommerce.order.model;

public enum OrderStatus {
    /** Stock is reserved; waiting for payment-service to report a successful payment. */
    PENDING_PAYMENT,
    PAID,
    /** Cancelled before payment; reserved stock has been returned. */
    CANCELLED
}
