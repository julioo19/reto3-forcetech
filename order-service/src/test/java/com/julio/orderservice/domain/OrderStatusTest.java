package com.julio.orderservice.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.assertj.core.api.Assertions.assertThat;
class OrderStatusTest {

    @ParameterizedTest(name = "{0} ==> {1} debe estar permitido")
    @CsvSource({
            "PENDING, CONFIRMED",
            "PENDING, CANCELLED",
            "PENDING, FAILED",
            "CONFIRMED, CANCELLED"
    })
    void validTransition(OrderStatus from, OrderStatus to) {
        assertThat(from.canTransitionTo(to)).isTrue();
    }
    @ParameterizedTest(name = "{0} → {1} debe estar bloqueado")
    @CsvSource({
            "CANCELLED, CANCELLED",   // cancelación duplicada
            "CANCELLED, CONFIRMED",
            "FAILED, CANCELLED",
            "FAILED, CONFIRMED",
            "CONFIRMED, PENDING",
            "CONFIRMED, FAILED",
            "PENDING, PENDING"
    })
    void invalidTransitions(OrderStatus from, OrderStatus to) {
        assertThat(from.canTransitionTo(to)).isFalse();
    }
}
