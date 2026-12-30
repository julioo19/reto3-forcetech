package com.julio.inventoryservice.exception;

public class InvalidQuantityException extends BusinessException {
    public InvalidQuantityException(int quantity) {
      super(ErrorCode.VALIDATION_ERROR, "La cantidad debe ser mayor a 0. Recibido: " + quantity);    }
}
