package com.example.ecommerce.payment.event;

import com.example.ecommerce.payment.service.PaymentService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventListener {

    private final PaymentService paymentService;

    public OrderEventListener(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @KafkaListener(topics = KafkaTopics.ORDER_EVENTS, groupId = "payment-service")
    public void onOrderEvent(OrderEvent event) {
        switch (event.type()) {
            case ORDER_PLACED -> paymentService.openPayment(event);
            case ORDER_CANCELLED -> paymentService.cancelPayment(event);
        }
    }
}
