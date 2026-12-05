package com.example.ecommerce.payment.service;

import com.example.ecommerce.payment.dto.PaymentResponse;
import com.example.ecommerce.payment.event.KafkaTopics;
import com.example.ecommerce.payment.event.OrderEvent;
import com.example.ecommerce.payment.event.PaymentEvent;
import com.example.ecommerce.payment.exception.PaymentException;
import com.example.ecommerce.payment.gateway.CardDetails;
import com.example.ecommerce.payment.gateway.ChargeResult;
import com.example.ecommerce.payment.gateway.DemoPaymentGateway;
import com.example.ecommerce.payment.model.Payment;
import com.example.ecommerce.payment.model.PaymentStatus;
import com.example.ecommerce.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository repository;
    private final DemoPaymentGateway gateway;
    private final KafkaTemplate<String, PaymentEvent> kafka;

    public PaymentService(PaymentRepository repository, DemoPaymentGateway gateway,
                          KafkaTemplate<String, PaymentEvent> kafka) {
        this.repository = repository;
        this.gateway = gateway;
        this.kafka = kafka;
    }

    /** ORDER_PLACED: open a pending payment for the order's total. Safe to receive twice. */
    public void openPayment(OrderEvent event) {
        if (repository.findByOrderId(event.orderId()).isPresent()) {
            log.info("Payment for order {} already exists; ignoring duplicate event", event.orderId());
            return;
        }
        try {
            repository.save(new Payment(event.orderId(), event.orderNumber(), event.amount()));
            log.info("Opened payment for order {} ({})", event.orderId(), event.amount());
        } catch (DataIntegrityViolationException e) {
            log.info("Payment for order {} was created concurrently; ignoring", event.orderId());
        }
    }

    /** ORDER_CANCELLED: void the payment if it hasn't been paid yet. */
    @Transactional
    public void cancelPayment(OrderEvent event) {
        repository.findByOrderId(event.orderId()).ifPresentOrElse(p -> {
            if (p.cancel()) {
                log.info("Cancelled payment {} for order {}", p.getId(), event.orderId());
            } else {
                log.warn("Order {} cancelled but payment {} is {}; left unchanged",
                        event.orderId(), p.getId(), p.getStatus());
            }
        }, () -> log.warn("Order {} cancelled but no payment exists for it", event.orderId()));
    }

    @Transactional(readOnly = true)
    public PaymentResponse findByOrderId(Long orderId) {
        return repository.findByOrderId(orderId)
                .map(PaymentResponse::from)
                .orElseThrow(() -> new PaymentException(HttpStatus.NOT_FOUND,
                        "No payment for order " + orderId + " yet"));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> findAll() {
        return repository.findAll().stream().map(PaymentResponse::from).toList();
    }

    /**
     * Charges the card through the demo gateway.
     * Approved: payment SUCCEEDED and PAYMENT_COMPLETED is published so order-service marks the order PAID.
     * Declined: payment back to PENDING with the reason, and a 402 so the page can show it and let them retry.
     */
    public PaymentResponse pay(Long paymentId, CardDetails card) {
        Payment payment = claim(paymentId);

        ChargeResult result = gateway.charge(card, payment.getAmount());
        if (!result.approved()) {
            payment.decline(result.declineReason(), result.cardBrand(), result.cardLast4());
            repository.save(payment);
            log.info("Payment {} declined: {} ({})", paymentId, result.declineReason(), card);
            throw new PaymentException(HttpStatus.PAYMENT_REQUIRED, result.declineReason());
        }

        payment.succeed(result.transactionRef(), result.cardBrand(), result.cardLast4());
        payment = repository.save(payment);
        log.info("Payment {} approved, txn {}", paymentId, result.transactionRef());

        publishCompleted(payment);
        return PaymentResponse.from(payment);
    }

    /** Moves PENDING -> PROCESSING. The @Version check makes a double-click fail instead of charging twice. */
    private Payment claim(Long paymentId) {
        Payment payment = repository.findById(paymentId)
                .orElseThrow(() -> new PaymentException(HttpStatus.NOT_FOUND, "No payment with id " + paymentId));
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new PaymentException(HttpStatus.CONFLICT, switch (payment.getStatus()) {
                case SUCCEEDED -> "This order has already been paid.";
                case CANCELLED -> "This order was cancelled.";
                case PROCESSING -> "A payment for this order is already in progress.";
                case PENDING -> throw new IllegalStateException();
            });
        }
        payment.startProcessing();
        try {
            return repository.saveAndFlush(payment);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new PaymentException(HttpStatus.CONFLICT, "A payment for this order is already in progress.");
        }
    }

    private void publishCompleted(Payment p) {
        PaymentEvent event = new PaymentEvent(PaymentEvent.Type.PAYMENT_COMPLETED,
                p.getId(), p.getOrderId(), p.getAmount(), p.getTransactionRef());
        try {
            kafka.send(KafkaTopics.PAYMENT_EVENTS, String.valueOf(p.getOrderId()), event).get(10, TimeUnit.SECONDS);
        } catch (Exception e) {
            // The charge already went through, so don't fail the request. A transactional outbox
            // would guarantee delivery; here we log loudly so it can be replayed by hand.
            log.error("Payment {} succeeded but PAYMENT_COMPLETED could not be published: {}", p.getId(), event, e);
        }
    }
}
