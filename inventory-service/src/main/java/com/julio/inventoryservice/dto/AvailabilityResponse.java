package com.julio.inventoryservice.dto;

public record AvailabilityResponse(
    Long productId,
    Integer requestedQuantity,
    Integer availableStock,
    Boolean available
) {}
