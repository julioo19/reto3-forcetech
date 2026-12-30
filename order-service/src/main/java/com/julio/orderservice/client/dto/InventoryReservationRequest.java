package com.julio.orderservice.client.dto;

import java.util.List;

public record InventoryReservationRequest (
  List<InventoryReservationItem> items
){}
