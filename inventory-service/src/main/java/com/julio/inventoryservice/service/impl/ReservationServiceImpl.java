package com.julio.inventoryservice.service.impl;

import com.julio.inventoryservice.dto.ReservationItemRequest;
import com.julio.inventoryservice.dto.ReservationRequest;
import com.julio.inventoryservice.exception.InvalidQuantityException;
import com.julio.inventoryservice.exception.ProductNotFoundException;
import com.julio.inventoryservice.exception.StockInsufficientException;
import com.julio.inventoryservice.repository.ProductRepository;
import com.julio.inventoryservice.service.ReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class ReservationServiceImpl implements ReservationService {
    private final ProductRepository productRepository;

    @Override
    @Transactional
    public Mono<Void> reserve(ReservationRequest request) {
        return Flux.fromIterable(request.items())
                .concatMap(this::reserveItem)
                .then();
    }

    @Override
    @Transactional
    public Mono<Void> release(ReservationRequest request) {
        return Flux.fromIterable(request.items())
                .concatMap(this::releaseItem)
                .then();
    }

    private Mono<Void> reserveItem(ReservationItemRequest item) {
        if (item.quantity() <= 0) {
            return Mono.error(new InvalidQuantityException(item.quantity()));
        }
        return productRepository.decreaseStock(item.productId(), item.quantity())
                .flatMap(rows -> rows == 1
                        ? Mono.empty()
                        : resolveReserveFailure(item));
    }

    private Mono<Void> resolveReserveFailure(ReservationItemRequest item) {
        return productRepository.existsById(item.productId())
                .flatMap(exists -> Mono.error(exists
                        ? new StockInsufficientException(item.productId(), item.quantity())
                        : new ProductNotFoundException(item.productId())));
    }

    private Mono<Void> releaseItem(ReservationItemRequest item) {
        if (item.quantity() <= 0) {
            return Mono.error(new InvalidQuantityException(item.quantity()));
        }
        return productRepository.increaseStock(item.productId(), item.quantity())
                .flatMap(rows -> rows == 1
                        ? Mono.empty()
                        : Mono.error(new ProductNotFoundException(item.productId())));
    }
}
