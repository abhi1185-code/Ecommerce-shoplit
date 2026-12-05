package com.example.ecommerce.payment.gateway;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

class DemoPaymentGatewayTest {

    private final DemoPaymentGateway gateway = new DemoPaymentGateway(0);
    private final int nextYear = YearMonth.now().getYear() + 1;

    private ChargeResult charge(String number) {
        return gateway.charge(new CardDetails("Test User", number, 12, nextYear, "123"), new BigDecimal("10.00"));
    }

    @Test
    void successCardIsApprovedWithTransactionRef() {
        ChargeResult r = charge("4242 4242 4242 4242");
        assertThat(r.approved()).isTrue();
        assertThat(r.transactionRef()).startsWith("txn_");
        assertThat(r.cardBrand()).isEqualTo("Visa");
        assertThat(r.cardLast4()).isEqualTo("4242");
    }

    @Test
    void testDeclineCardsAreDeclinedWithReason() {
        assertThat(charge("4000000000000002").declineReason()).isEqualTo("Your card was declined.");
        assertThat(charge("4000000000009995").declineReason()).isEqualTo("Your card has insufficient funds.");
    }

    @Test
    void typoInCardNumberFailsLuhn() {
        ChargeResult r = charge("4242 4242 4242 4241");
        assertThat(r.approved()).isFalse();
        assertThat(r.declineReason()).isEqualTo("Your card number is invalid.");
    }

    @Test
    void expiredCardIsDeclined() {
        ChargeResult r = gateway.charge(new CardDetails("Test User", "4242424242424242", 1, 2020, "123"),
                BigDecimal.ONE);
        assertThat(r.declineReason()).isEqualTo("Your card has expired.");
    }

    @Test
    void cardDetailsToStringNeverLeaksTheNumber() {
        assertThat(new CardDetails("A", "4242424242424242", 1, 2030, "999").toString())
                .doesNotContain("424242424242").doesNotContain("999").endsWith("****4242]");
    }
}
