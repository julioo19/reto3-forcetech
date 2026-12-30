package com.julio.orderservice.exception;

public class OrderConflictException extends BusinessException {
    public OrderConflictException(Long orderId) {

      super(ErrorCode.ORDER_CONFLICT, "El pedido " + orderId + " fue modificado por otra operacion");
    }
}
