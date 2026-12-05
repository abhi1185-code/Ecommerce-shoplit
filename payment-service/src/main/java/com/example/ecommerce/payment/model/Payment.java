package com.example.ecommerce.payment.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * One payment per order. The amount comes from the ORDER_PLACED event, never from the browser,
 * so a customer can't change what they're charged. Only the card's last 4 digits and brand are stored.
 */
@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long orderId;

    @Column(nullable = false)
    private String orderNumber;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    private String transactionRef;
    private String cardBrand;
    private String cardLast4;
    private String lastFailureReason;
    private int attempts;

    @Column(nullable = false)
    private Instant createdAt;
    private Instant updatedAt;

    /** Optimistic lock: two concurrent "Pay" requests can't both move PENDING -> PROCESSING. */
    @Version
    private long version;

    protected Payment() {
        // for JPA
    }

    public Payment(Long orderId, String orderNumber, BigDecimal amount) {
        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.amount = amount;
        this.status = PaymentStatus.PENDING;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    public void startProcessing() {
        requireStatus(PaymentStatus.PENDING);
        status = PaymentStatus.PROCESSING;
        attempts++;
        touch();
    }

    public void succeed(String transactionRef, String cardBrand, String cardLast4) {
        requireStatus(PaymentStatus.PROCESSING);
        this.status = PaymentStatus.SUCCEEDED;
        this.transactionRef = transactionRef;
        this.cardBrand = cardBrand;
        this.cardLast4 = cardLast4;
        this.lastFailureReason = null;
        touch();
    }

    /** A declined card goes back to PENDING so the customer can try another card. */
    public void decline(String reason, String cardBrand, String cardLast4) {
        requireStatus(PaymentStatus.PROCESSING);
        this.status = PaymentStatus.PENDING;
        this.lastFailureReason = reason;
        this.cardBrand = cardBrand;
        this.cardLast4 = cardLast4;
        touch();
    }

    /** @return true if this call changed the status. */
    public boolean cancel() {
        if (status != PaymentStatus.PENDING) {
            return false;
        }
        status = PaymentStatus.CANCELLED;
        touch();
        return true;
    }

    private void requireStatus(PaymentStatus expected) {
        if (status != expected) {
            throw new IllegalStateException("Payment " + id + " is " + status + ", expected " + expected);
        }
    }

    private void touch() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public String getOrderNumber() { return orderNumber; }
    public BigDecimal getAmount() { return amount; }
    public PaymentStatus getStatus() { return status; }
    public String getTransactionRef() { return transactionRef; }
    public String getCardBrand() { return cardBrand; }
    public String getCardLast4() { return cardLast4; }
    public String getLastFailureReason() { return lastFailureReason; }
    public int getAttempts() { return attempts; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
