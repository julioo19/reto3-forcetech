package com.julio.inventoryservice.controller;


import com.julio.inventoryservice.dto.AvailabilityResponse;
import com.julio.inventoryservice.dto.ProductResponse;
import com.julio.inventoryservice.service.ProductService;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/inventory/products")
@RequiredArgsConstructor
public class ProductController {
    private final ProductService productService;

    @GetMapping
    public Flux<ProductResponse> findAll() {
        return productService.findAll();
    }

    @GetMapping("/{id}")
    public Mono<ProductResponse> findById(@PathVariable @Positive Long id) {
        return productService.findById(id);
    }

    @GetMapping("/{id}/availability")
    public Mono<AvailabilityResponse> checkAvailability(
            @PathVariable Long id,
            @RequestParam @Positive Integer quantity) {
        return productService.checkAvailability(id, quantity);
    }



}
