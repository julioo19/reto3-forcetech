package com.julio.inventoryservice.exception;


public class ProductNotFoundException extends BusinessException{
    public ProductNotFoundException(Long productId) {
        super(ErrorCode.PRODUCT_NOT_FOUND, "Producto " + productId + " no encontrado");
    }
}
