package com.julio.inventoryservice.service;

import com.julio.inventoryservice.dto.ReservationRequest;
import reactor.core.publisher.Mono;

public interface ReservationService {
    Mono<Void> reserve(ReservationRequest request);
    Mono<Void> release(ReservationRequest request);
}
