package com.example.ecommerce.order.event;

import com.example.ecommerce.order.model.Order;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class OrderEventPublisher {

    private final KafkaTemplate<String, OrderEvent> kafka;

    public OrderEventPublisher(KafkaTemplate<String, OrderEvent> kafka) {
        this.kafka = kafka;
    }

    /**
     * Sends and waits for the broker's ack, so callers know the event really went out.
     * Keyed by order id: all events for one order land on the same partition, in order.
     */
    public void publish(OrderEvent.Type type, Order order) throws Exception {
        OrderEvent event = new OrderEvent(type, order.getId(), order.getOrderNumber(), order.getTotalAmount());
        kafka.send(KafkaTopics.ORDER_EVENTS, String.valueOf(order.getId()), event).get(10, TimeUnit.SECONDS);
    }
}
