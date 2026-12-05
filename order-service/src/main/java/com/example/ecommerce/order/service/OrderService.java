package com.example.ecommerce.order.service;

import com.example.ecommerce.order.client.InventoryClient;
import com.example.ecommerce.order.client.InventoryClient.StockItem;
import com.example.ecommerce.order.client.InventoryClient.StockRequest;
import com.example.ecommerce.order.client.ProductClient;
import com.example.ecommerce.order.client.ProductClient.ProductDto;
import com.example.ecommerce.order.dto.OrderRequest;
import com.example.ecommerce.order.dto.OrderResponse;
import com.example.ecommerce.order.event.OrderEvent;
import com.example.ecommerce.order.event.OrderEventPublisher;
import com.example.ecommerce.order.exception.OrderException;
import com.example.ecommerce.order.model.Order;
import com.example.ecommerce.order.model.OrderLine;
import com.example.ecommerce.order.repository.OrderRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final OrderRepository repository;
    private final ProductClient productClient;
    private final InventoryClient inventoryClient;
    private final OrderEventPublisher events;

    public OrderService(OrderRepository repository, ProductClient productClient,
                        InventoryClient inventoryClient, OrderEventPublisher events) {
        this.repository = repository;
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
        this.events = events;
    }

    /**
     * 1. Look up each product (price + name) in product-service (sync, Feign).
     * 2. Reserve all stock in inventory-service in one all-or-nothing call (sync, Feign).
     * 3. Save the order as PENDING_PAYMENT.
     * 4. Publish ORDER_PLACED to Kafka; payment-service opens a payment for it (async).
     * If 3 or 4 fails the stock is given back, since the services don't share a database transaction.
     */
    public OrderResponse placeOrder(OrderRequest request) {
        List<OrderLine> lines = request.items().stream().map(this::toOrderLine).toList();

        StockRequest stock = toStockRequest(lines);
        try {
            inventoryClient.reserve(stock);
        } catch (FeignException.Conflict e) {
            throw OrderException.conflict(detailOf(e));
        } catch (FeignException e) {
            throw OrderException.unavailable("Inventory service unavailable: " + e.getMessage());
        }

        Order order;
        try {
            order = repository.save(new Order(
                    new Order.Customer(request.customerName(), request.customerEmail(), request.shippingAddress()),
                    lines));
        } catch (RuntimeException e) {
            releaseQuietly(stock);
            throw e;
        }

        try {
            events.publish(OrderEvent.Type.ORDER_PLACED, order);
        } catch (Exception e) {
            // Without the event no payment would ever be opened, so undo the order rather than strand it.
            log.error("Could not publish ORDER_PLACED for order {}; cancelling it", order.getId(), e);
            order.cancel();
            repository.save(order);
            releaseQuietly(stock);
            throw OrderException.unavailable("Order could not be sent for payment, please try again.");
        }
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findAll() {
        return repository.findAll().stream().map(OrderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(Long id) {
        return OrderResponse.from(load(id));
    }

    /** Cancels an unpaid order, returns its stock, and tells payment-service (ORDER_CANCELLED) to void the payment. */
    public OrderResponse cancel(Long id) {
        Order order = load(id);
        try {
            order.cancel();
        } catch (IllegalStateException e) {
            throw OrderException.conflict(e.getMessage());
        }
        try {
            inventoryClient.release(toStockRequest(order.getLines()));
        } catch (FeignException e) {
            // Nothing saved yet, so the order stays PENDING_PAYMENT and the cancel can be retried.
            throw OrderException.unavailable("Could not return stock to inventory: " + e.getMessage());
        }
        try {
            order = repository.save(order);
        } catch (ObjectOptimisticLockingFailureException e) {
            // Payment landed while we were cancelling; it wins. Take back the stock we just released.
            reserveQuietly(toStockRequest(order.getLines()));
            throw OrderException.conflict("Order was paid while cancelling; it can no longer be cancelled");
        }
        try {
            events.publish(OrderEvent.Type.ORDER_CANCELLED, order);
        } catch (Exception e) {
            log.error("Order {} cancelled but ORDER_CANCELLED could not be published", order.getId(), e);
        }
        return OrderResponse.from(order);
    }

    /** Called for PAYMENT_COMPLETED. Kafka may redeliver, so an already-PAID order is fine. */
    @Transactional
    public void markPaid(Long orderId, String paymentReference) {
        Order order = repository.findById(orderId).orElse(null);
        if (order == null) {
            log.error("PAYMENT_COMPLETED for unknown order {} (txn {})", orderId, paymentReference);
            return;
        }
        switch (order.getStatus()) {
            case PAID -> log.info("Order {} already PAID; duplicate payment event ignored", orderId);
            case CANCELLED -> log.error("Payment {} received for CANCELLED order {}: needs a refund",
                    paymentReference, orderId);
            case PENDING_PAYMENT -> {
                order.markPaid(paymentReference);
                log.info("Order {} PAID (txn {})", orderId, paymentReference);
            }
        }
    }

    private OrderLine toOrderLine(OrderRequest.Item item) {
        ProductDto product;
        try {
            product = productClient.getBySku(item.skuCode());
        } catch (FeignException.NotFound e) {
            throw OrderException.notFound("Unknown product SKU: " + item.skuCode());
        } catch (FeignException e) {
            throw OrderException.unavailable("Product service unavailable: " + e.getMessage());
        }
        return new OrderLine(product.skuCode(), product.name(), product.price(), item.quantity());
    }

    private Order load(Long id) {
        return repository.findById(id).orElseThrow(() -> OrderException.notFound("No order with id " + id));
    }

    private static StockRequest toStockRequest(List<OrderLine> lines) {
        return new StockRequest(lines.stream().map(l -> new StockItem(l.getSkuCode(), l.getQuantity())).toList());
    }

    private void releaseQuietly(StockRequest stock) {
        try {
            inventoryClient.release(stock);
        } catch (RuntimeException e) {
            log.error("Failed to release reserved stock {}; needs manual fix", stock, e);
        }
    }

    private void reserveQuietly(StockRequest stock) {
        try {
            inventoryClient.reserve(stock);
        } catch (RuntimeException e) {
            log.error("Failed to re-reserve stock {} for a paid order; needs manual fix", stock, e);
        }
    }

    /** Pulls the "detail" field out of the downstream service's ProblemDetail body, if there is one. */
    private static String detailOf(FeignException e) {
        try {
            JsonNode detail = JSON.readTree(e.contentUTF8()).get("detail");
            if (detail != null) {
                return detail.asText();
            }
        } catch (Exception ignored) {
            // fall through to the generic message
        }
        return e.getMessage();
    }
}
