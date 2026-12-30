package com.julio.orderservice.dto;

public record OrderItemResponse(
   Long productId,
   Integer quantity
) {}
