package com.julio.orderservice.dto;

import com.julio.orderservice.domain.OrderStatus;

import java.time.Instant;

public record OrderStatusHistoryResponse(
   OrderStatus fromStatus,
   OrderStatus toStatus,
   String reason,
   String traceId,
   Instant changedAt
) {}
