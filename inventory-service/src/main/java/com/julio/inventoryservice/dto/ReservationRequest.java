package com.julio.inventoryservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record ReservationRequest(
        @NotEmpty List<@Valid ReservationItemRequest> items
) {}
