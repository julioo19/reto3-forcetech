package com.julio.orderservice.client.dto;

import java.time.Instant;

public record InventoryErrorResponse(
   Instant timestamp,
   Integer status,
   String code,
   String message,
   String traceId
) {}
