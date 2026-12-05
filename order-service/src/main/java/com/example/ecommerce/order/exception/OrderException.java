package com.example.ecommerce.order.exception;

import org.springframework.http.HttpStatus;

/** A failure placing or changing an order, carrying the HTTP status the caller should see. */
public class OrderException extends RuntimeException {

    private final HttpStatus status;

    public OrderException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static OrderException notFound(String message) {
        return new OrderException(HttpStatus.NOT_FOUND, message);
    }

    public static OrderException conflict(String message) {
        return new OrderException(HttpStatus.CONFLICT, message);
    }

    public static OrderException unavailable(String message) {
        return new OrderException(HttpStatus.SERVICE_UNAVAILABLE, message);
    }
}
