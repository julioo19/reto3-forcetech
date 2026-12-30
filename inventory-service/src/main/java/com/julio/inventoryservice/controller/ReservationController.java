package com.julio.inventoryservice.controller;

import com.julio.inventoryservice.dto.ReservationRequest;
import com.julio.inventoryservice.service.ReservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/inventory/reservations")
@RequiredArgsConstructor
public class ReservationController {
    private final ReservationService reservationService;

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> reserve(@Valid @RequestBody ReservationRequest request) {
        return reservationService.reserve(request);
    }

    @PostMapping("/release")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> release(@Valid @RequestBody ReservationRequest request) {
        return reservationService.release(request);
    }
}
