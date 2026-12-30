package com.julio.inventoryservice.dto;

import java.math.BigDecimal;

public record ProductResponse(
        Long idProduct,
        String sku,
        String productName,
        BigDecimal productPrice,
        Integer stock) {}
