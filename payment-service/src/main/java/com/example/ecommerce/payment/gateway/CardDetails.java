package com.example.ecommerce.payment.gateway;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Card data as typed by the customer. Used for one charge and never persisted. */
public record CardDetails(
        @NotBlank String cardholderName,
        @NotBlank String cardNumber,
        @Min(1) @Max(12) int expiryMonth,
        @Min(2000) @Max(2100) int expiryYear,
        @Pattern(regexp = "\\d{3,4}", message = "must be 3 or 4 digits") String cvv) {

    /** Digits only, so "4242 4242 4242 4242" and "4242-4242-4242-4242" are treated the same. */
    public String digits() {
        return cardNumber.replaceAll("[\\s-]", "");
    }

    @Override
    public String toString() {
        // Never let a full card number or CVV end up in a log line.
        String d = digits();
        return "CardDetails[****" + (d.length() >= 4 ? d.substring(d.length() - 4) : "") + "]";
    }
}
