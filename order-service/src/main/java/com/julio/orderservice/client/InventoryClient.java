package com.julio.orderservice.client;

import com.julio.orderservice.client.dto.InventoryErrorResponse;
import com.julio.orderservice.client.dto.InventoryReservationRequest;
import com.julio.orderservice.exception.InventoryUnavailableException;
import com.julio.orderservice.exception.ProductNotFoundException;
import com.julio.orderservice.exception.StockInsufficientException;
import java.util.concurrent.TimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryClient {
    private static final Duration TIMEOUT = Duration.ofSeconds(3);

    private final WebClient inventoryWebClient;

    public Mono<Void> reserve(InventoryReservationRequest request) {
        return post("/api/v1/inventory/reservations", request);
    }

    public Mono<Void> release(InventoryReservationRequest request) {
        return post("/api/v1/inventory/reservations/release", request);
    }

    private Mono<Void> post(String uri, InventoryReservationRequest request) {
        return inventoryWebClient.post()
                .uri(uri)
                .bodyValue(request)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::toBusinessException)
                .toBodilessEntity()
                .timeout(TIMEOUT)
                .onErrorMap(this::isConnectivityError, ex -> {
                    log.error("Inventory Service no disponible: {}", ex.getMessage());
                    return new InventoryUnavailableException();
                })
                .then();
    }

    private Mono<Throwable> toBusinessException(ClientResponse response) {
        if (response.statusCode().is5xxServerError()) {
            return Mono.just(new InventoryUnavailableException());
        }
        return response.bodyToMono(InventoryErrorResponse.class)
                .map(error -> switch (error.code()) {
                    case "STOCK_INSUFFICIENT" -> (Throwable) new StockInsufficientException(error.message());
                    case "PRODUCT_NOT_FOUND"  -> new ProductNotFoundException(error.message());
                    default -> new InventoryUnavailableException();
                })
                .switchIfEmpty(Mono.fromSupplier(InventoryUnavailableException::new));
    }

    private boolean isConnectivityError(Throwable ex) {
        return ex instanceof WebClientRequestException || ex instanceof TimeoutException;
    }

}
