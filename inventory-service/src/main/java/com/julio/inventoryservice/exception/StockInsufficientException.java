package com.julio.inventoryservice.exception;

public class StockInsufficientException extends BusinessException {
    public StockInsufficientException(Long productId, int requested) {
      super(ErrorCode.STOCK_INSUFFICIENT, "Stock insuficiente para el producto: " + productId + ", solicitado: " + requested);
  }
}
