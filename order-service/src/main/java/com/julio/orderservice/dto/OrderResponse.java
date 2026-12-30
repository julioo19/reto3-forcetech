package com.julio.orderservice.dto;

import com.julio.orderservice.domain.OrderStatus;

import java.time.Instant;
import java.util.List;

public record OrderResponse(
   Long idOrder,
   String customerId,
   OrderStatus status,
   List<OrderItemResponse> items,
   Instant createdAt,
   Instant updatedAt
) {}
