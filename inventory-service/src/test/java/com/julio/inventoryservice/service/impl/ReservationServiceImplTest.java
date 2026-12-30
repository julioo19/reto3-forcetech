package com.julio.inventoryservice.service.impl;

import com.julio.inventoryservice.dto.ReservationItemRequest;
import com.julio.inventoryservice.dto.ReservationRequest;
import com.julio.inventoryservice.exception.InvalidQuantityException;
import com.julio.inventoryservice.exception.ProductNotFoundException;
import com.julio.inventoryservice.exception.StockInsufficientException;
import com.julio.inventoryservice.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceImplTest {
    @Mock
    private ProductRepository productRepository;
    @InjectMocks
    private ReservationServiceImpl reservationService;

    @Test
    void reserveWithEnoughStockCompletes() {
        ReservationRequest request = new ReservationRequest(List.of(new ReservationItemRequest(1L, 2)));
        when(productRepository.decreaseStock(1L, 2)).thenReturn(Mono.just(1));
        StepVerifier.create(reservationService.reserve(request))
                .verifyComplete();

        verify(productRepository).decreaseStock(1L, 2);
    }


    @Test
    void reserveWithoutStockThrowsStockInsufficient() {
        ReservationRequest request = new ReservationRequest(List.of(new ReservationItemRequest(4L, 1)));
        when(productRepository.decreaseStock(4L, 1)).thenReturn(Mono.just(0));
        when(productRepository.existsById(4L)).thenReturn(Mono.just(true));

        StepVerifier.create(reservationService.reserve(request))
                .expectError(StockInsufficientException.class)
                .verify();
    }

    @Test
    void reserveProductNotFoundThrowsProductNotFound() {
        ReservationRequest request = new ReservationRequest(List.of(new ReservationItemRequest(999L, 1)));
        when(productRepository.decreaseStock(999L, 1)).thenReturn(Mono.just(0));
        when(productRepository.existsById(999L)).thenReturn(Mono.just(false));
        StepVerifier.create(reservationService.reserve(request))
                .expectError(ProductNotFoundException.class)
                .verify();
    }

    @Test
    void reserveWithInvalidQuantitythrowsInvalidQuantity() {
        ReservationRequest request = new ReservationRequest(List.of(new ReservationItemRequest(4L, -1)));
        StepVerifier.create(reservationService.reserve(request))
                .expectError(InvalidQuantityException.class)
                .verify();
        verifyNoInteractions(productRepository);
    }

    @Test
    void releaseExistingProductCompletes() {
        ReservationRequest request = new ReservationRequest(List.of(new ReservationItemRequest(1L, 2)));
        when(productRepository.increaseStock(1L, 2)).thenReturn(Mono.just(1));
        StepVerifier.create(reservationService.release(request))
                .verifyComplete();

        verify(productRepository).increaseStock(1L, 2);
    }
}
