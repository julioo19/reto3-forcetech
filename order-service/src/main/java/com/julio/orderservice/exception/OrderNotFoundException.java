package com.julio.orderservice.exception;

public class OrderNotFoundException extends BusinessException {
    public OrderNotFoundException(Long orderId) {
        super(ErrorCode.ORDER_NOT_FOUND, "Pedido " + orderId + " no encontrado");
    }
}
