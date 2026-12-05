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
import com.example.ecommerce.order.model.OrderStatus;
import com.example.ecommerce.order.repository.OrderRepository;
import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderServiceTest {

    private OrderRepository repository;
    private ProductClient productClient;
    private InventoryClient inventoryClient;
    private OrderEventPublisher events;
    private OrderService service;

    @BeforeEach
    void setUp() {
        repository = mock(OrderRepository.class);
        productClient = mock(ProductClient.class);
        inventoryClient = mock(InventoryClient.class);
        events = mock(OrderEventPublisher.class);
        service = new OrderService(repository, productClient, inventoryClient, events);

        when(productClient.getBySku("PHONE"))
                .thenReturn(new ProductDto(1L, "PHONE", "Phone", new BigDecimal("100.00")));
        when(productClient.getBySku("CABLE"))
                .thenReturn(new ProductDto(2L, "CABLE", "Cable", new BigDecimal("5.50")));
        when(repository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private static OrderRequest request(OrderRequest.Item... items) {
        return new OrderRequest("Asha", "asha@example.com", "12 MG Road, Pune", List.of(items));
    }

    private static Order pendingOrder() {
        return new Order(new Order.Customer("Asha", "asha@example.com", "Pune"),
                List.of(new OrderLine("PHONE", "Phone", new BigDecimal("100.00"), 2)));
    }

    @Test
    void placesOrderAwaitingPaymentAndPublishesOrderPlaced() throws Exception {
        OrderResponse response = service.placeOrder(request(
                new OrderRequest.Item("PHONE", 2),
                new OrderRequest.Item("CABLE", 3)));

        assertThat(response.status()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(response.totalAmount()).isEqualByComparingTo("216.50");
        assertThat(response.customerEmail()).isEqualTo("asha@example.com");
        verify(inventoryClient).reserve(new StockRequest(List.of(
                new StockItem("PHONE", 2), new StockItem("CABLE", 3))));
        verify(events).publish(eq(OrderEvent.Type.ORDER_PLACED), any(Order.class));
    }

    @Test
    void unknownSkuIsNotFoundAndReservesNothing() {
        when(productClient.getBySku("NOPE")).thenThrow(feignError(404, ""));

        assertThatThrownBy(() -> service.placeOrder(request(new OrderRequest.Item("NOPE", 1))))
                .isInstanceOf(OrderException.class)
                .extracting(e -> ((OrderException) e).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        verify(inventoryClient, never()).reserve(any());
        verify(repository, never()).save(any());
    }

    @Test
    void outOfStockIsConflictWithInventoryMessageAndSavesNothing() {
        doThrow(feignError(409, "{\"detail\":\"Insufficient stock: PHONE (requested 2, available 1)\"}"))
                .when(inventoryClient).reserve(any());

        assertThatThrownBy(() -> service.placeOrder(request(new OrderRequest.Item("PHONE", 2))))
                .isInstanceOf(OrderException.class)
                .hasMessage("Insufficient stock: PHONE (requested 2, available 1)")
                .extracting(e -> ((OrderException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT);
        verify(repository, never()).save(any());
    }

    @Test
    void releasesReservedStockWhenSavingTheOrderFails() {
        when(repository.save(any(Order.class))).thenThrow(new RuntimeException("db down"));

        assertThatThrownBy(() -> service.placeOrder(request(new OrderRequest.Item("PHONE", 1))))
                .hasMessage("db down");
        verify(inventoryClient).release(new StockRequest(List.of(new StockItem("PHONE", 1))));
    }

    @Test
    void kafkaDownCancelsTheOrderAndReleasesStock() throws Exception {
        doThrow(new RuntimeException("broker down")).when(events).publish(any(), any());

        assertThatThrownBy(() -> service.placeOrder(request(new OrderRequest.Item("PHONE", 1))))
                .isInstanceOf(OrderException.class)
                .extracting(e -> ((OrderException) e).getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        verify(inventoryClient).release(new StockRequest(List.of(new StockItem("PHONE", 1))));
    }

    @Test
    void cancelReturnsStockPublishesEventAndCannotBeRepeated() throws Exception {
        Order order = pendingOrder();
        when(repository.findById(7L)).thenReturn(Optional.of(order));

        assertThat(service.cancel(7L).status()).isEqualTo(OrderStatus.CANCELLED);
        verify(inventoryClient).release(new StockRequest(List.of(new StockItem("PHONE", 2))));
        verify(events).publish(OrderEvent.Type.ORDER_CANCELLED, order);

        assertThatThrownBy(() -> service.cancel(7L))
                .isInstanceOf(OrderException.class)
                .extracting(e -> ((OrderException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void paymentEventMarksOrderPaidAndDuplicatesAreHarmless() {
        Order order = pendingOrder();
        when(repository.findById(7L)).thenReturn(Optional.of(order));

        service.markPaid(7L, "txn_123");
        service.markPaid(7L, "txn_123"); // Kafka redelivery

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(order.getPaymentReference()).isEqualTo("txn_123");
    }

    @Test
    void paidOrderCannotBeCancelled() {
        Order order = pendingOrder();
        order.markPaid("txn_1");
        when(repository.findById(7L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.cancel(7L))
                .isInstanceOf(OrderException.class)
                .extracting(e -> ((OrderException) e).getStatus()).isEqualTo(HttpStatus.CONFLICT);
        verify(inventoryClient, never()).release(any());
    }

    private static FeignException feignError(int status, String body) {
        Request request = Request.create(Request.HttpMethod.GET, "http://test", Map.of(), null,
                StandardCharsets.UTF_8, null);
        return FeignException.errorStatus("call", feign.Response.builder()
                .status(status)
                .request(request)
                .headers(Map.of())
                .body(body, StandardCharsets.UTF_8)
                .build());
    }
}
