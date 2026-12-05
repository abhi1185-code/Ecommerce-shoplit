package com.example.ecommerce.order.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String orderNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false)
    private String customerName;

    @Column(nullable = false)
    private String customerEmail;

    @Column(nullable = false, length = 500)
    private String shippingAddress;

    /** Set from the PAYMENT_COMPLETED event. */
    private String paymentReference;

    @Column(nullable = false)
    private Instant createdAt;

    /** Eager: an order is never used without its lines, and cancel() reads them outside a transaction. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "order_lines", joinColumns = @JoinColumn(name = "order_id"))
    private List<OrderLine> lines = new ArrayList<>();

    /** Optimistic lock: a cancel and a payment arriving at the same time can't both win. */
    @Version
    private long version;

    protected Order() {
        // for JPA
    }

    public Order(Customer customer, List<OrderLine> lines) {
        this.orderNumber = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.status = OrderStatus.PENDING_PAYMENT;
        this.customerName = customer.name();
        this.customerEmail = customer.email();
        this.shippingAddress = customer.shippingAddress();
        this.createdAt = Instant.now();
        this.lines = new ArrayList<>(lines);
        this.totalAmount = lines.stream().map(OrderLine::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public record Customer(String name, String email, String shippingAddress) {
    }

    /** Only an unpaid order can be cancelled; refunds are out of scope for this demo. */
    public void cancel() {
        if (status != OrderStatus.PENDING_PAYMENT) {
            throw new IllegalStateException("Order " + orderNumber + " is " + status + " and can no longer be cancelled");
        }
        status = OrderStatus.CANCELLED;
    }

    public void markPaid(String paymentReference) {
        if (status != OrderStatus.PENDING_PAYMENT) {
            throw new IllegalStateException("Order " + orderNumber + " is " + status + ", not awaiting payment");
        }
        this.status = OrderStatus.PAID;
        this.paymentReference = paymentReference;
    }

    public Long getId() { return id; }
    public String getOrderNumber() { return orderNumber; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getCustomerName() { return customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public String getShippingAddress() { return shippingAddress; }
    public String getPaymentReference() { return paymentReference; }
    public Instant getCreatedAt() { return createdAt; }
    public List<OrderLine> getLines() { return List.copyOf(lines); }
}
