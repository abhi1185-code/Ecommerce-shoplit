package com.example.ecommerce.order.event;

import com.example.ecommerce.order.service.OrderService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventListener {

    private final OrderService orderService;

    public PaymentEventListener(OrderService orderService) {
        this.orderService = orderService;
    }

    @KafkaListener(topics = KafkaTopics.PAYMENT_EVENTS, groupId = "order-service")
    public void onPaymentEvent(PaymentEvent event) {
        switch (event.type()) {
            case PAYMENT_COMPLETED -> orderService.markPaid(event.orderId(), event.transactionRef());
        }
    }
}
