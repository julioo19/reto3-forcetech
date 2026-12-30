package com.julio.orderservice.domain;

public enum OrderStatus {
    PENDING,
    CONFIRMED,
    CANCELLED,
    FAILED;

    public boolean canTransitionTo(OrderStatus next) {
        return switch (this) {
            case PENDING -> next == CONFIRMED || next == CANCELLED || next == FAILED;
            case CONFIRMED -> next == CANCELLED;
            case CANCELLED, FAILED -> false;
        };
    }
}
