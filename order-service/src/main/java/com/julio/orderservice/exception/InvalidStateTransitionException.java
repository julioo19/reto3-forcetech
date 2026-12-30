package com.julio.orderservice.exception;

import com.julio.orderservice.domain.OrderStatus;

public class InvalidStateTransitionException extends BusinessException {
    public InvalidStateTransitionException(Long orderId, OrderStatus from, OrderStatus to) {
        super(ErrorCode.INVALID_STATE_TRANSITION,"El pedido " + orderId + " no puede pasar de " + from + " a " + to);
    }
}
