package com.julio.orderservice.exception;

import com.julio.orderservice.domain.OrderStatus;

public class OrderNotReorderableException extends BusinessException {
    public OrderNotReorderableException(Long orderId, OrderStatus current) {
        super(ErrorCode.INVALID_STATE_TRANSITION,
                "El pedido " + orderId + " no se puede repetir: está en " + current + " y debe estar en CONFIRMED");
    }
}
