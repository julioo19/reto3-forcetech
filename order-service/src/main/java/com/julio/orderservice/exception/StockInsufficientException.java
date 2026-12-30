package com.julio.orderservice.exception;

public class StockInsufficientException extends BusinessException {
    public StockInsufficientException(String message) {
        super(ErrorCode.STOCK_INSUFFICIENT, message);
    }
}
