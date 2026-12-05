package com.example.ecommerce.payment.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Map;
import java.util.UUID;

/**
 * A fake card processor that behaves like a payment provider's test mode. No money moves.
 *
 * <pre>
 *   4242 4242 4242 4242  -> approved
 *   4000 0000 0000 0002  -> declined: card declined
 *   4000 0000 0000 9995  -> declined: insufficient funds
 *   4000 0000 0000 0069  -> declined: expired card
 *   any other number that passes the Luhn check -> approved
 * </pre>
 */
@Component
public class DemoPaymentGateway {

    private static final Map<String, String> DECLINING_CARDS = Map.of(
            "4000000000000002", "Your card was declined.",
            "4000000000009995", "Your card has insufficient funds.",
            "4000000000000069", "Your card has expired.");

    private final long latencyMillis;

    public DemoPaymentGateway(@Value("${demo-gateway.latency-ms:800}") long latencyMillis) {
        this.latencyMillis = latencyMillis;
    }

    public ChargeResult charge(CardDetails card, BigDecimal amount) {
        simulateNetworkLatency();

        String number = card.digits();
        String brand = brandOf(number);
        String last4 = number.length() >= 4 ? number.substring(number.length() - 4) : number;

        if (!number.matches("\\d{12,19}") || !passesLuhn(number)) {
            return ChargeResult.declined("Your card number is invalid.", brand, last4);
        }
        if (YearMonth.of(card.expiryYear(), card.expiryMonth()).isBefore(YearMonth.now())) {
            return ChargeResult.declined("Your card has expired.", brand, last4);
        }
        String decline = DECLINING_CARDS.get(number);
        if (decline != null) {
            return ChargeResult.declined(decline, brand, last4);
        }
        String txn = "txn_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        return ChargeResult.approved(txn, brand, last4);
    }

    static String brandOf(String number) {
        if (number.startsWith("4")) return "Visa";
        if (number.matches("5[1-5].*") || number.matches("2[2-7].*")) return "Mastercard";
        if (number.matches("3[47].*")) return "Amex";
        if (number.matches("60.*|65.*|81.*|82.*|508.*")) return "RuPay";
        return "Card";
    }

    /** Standard checksum every real card number satisfies; catches most typos. */
    static boolean passesLuhn(String number) {
        int sum = 0;
        boolean doubleIt = false;
        for (int i = number.length() - 1; i >= 0; i--) {
            int d = number.charAt(i) - '0';
            if (doubleIt) {
                d *= 2;
                if (d > 9) d -= 9;
            }
            sum += d;
            doubleIt = !doubleIt;
        }
        return sum % 10 == 0;
    }

    private void simulateNetworkLatency() {
        if (latencyMillis <= 0) return;
        try {
            Thread.sleep(latencyMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
