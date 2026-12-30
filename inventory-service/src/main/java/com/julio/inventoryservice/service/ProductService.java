package com.julio.inventoryservice.service;


import com.julio.inventoryservice.dto.AvailabilityResponse;
import com.julio.inventoryservice.dto.ProductResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ProductService {
    Flux<ProductResponse> findAll();
    Mono<ProductResponse> findById(Long id);
    Mono<AvailabilityResponse> checkAvailability(Long productId, int quantity);
}
