package com.julio.orderservice.exception;

public class InventoryUnavailableException extends BusinessException {
    public InventoryUnavailableException() {
        super(ErrorCode.INVENTORY_UNAVAILABLE, "Inventory Service no disponible");
    }
}
