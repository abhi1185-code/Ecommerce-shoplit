package com.example.ecommerce.payment.model;

public enum PaymentStatus {
    /** Waiting for the customer to pay. A declined card leaves the payment here so they can retry. */
    PENDING,
    /** A charge is in flight; blocks a second concurrent "Pay" click. */
    PROCESSING,
    SUCCEEDED,
    /** The order was cancelled before it was paid. */
    CANCELLED
}
