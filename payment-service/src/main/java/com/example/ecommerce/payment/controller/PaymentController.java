package com.example.ecommerce.payment.controller;

import com.example.ecommerce.payment.dto.PaymentResponse;
import com.example.ecommerce.payment.gateway.CardDetails;
import com.example.ecommerce.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping
    public List<PaymentResponse> findAll() {
        return paymentService.findAll();
    }

    /** 404 until the ORDER_PLACED event has been consumed; the checkout page polls this. */
    @GetMapping("/order/{orderId}")
    public PaymentResponse findByOrder(@PathVariable Long orderId) {
        return paymentService.findByOrderId(orderId);
    }

    /** 200 approved, 402 declined (retry allowed), 409 already paid / cancelled / in progress. */
    @PostMapping("/{paymentId}/pay")
    public PaymentResponse pay(@PathVariable Long paymentId, @Valid @RequestBody CardDetails card) {
        return paymentService.pay(paymentId, card);
    }
}
