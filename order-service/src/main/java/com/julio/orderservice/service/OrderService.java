package com.julio.orderservice.service;

import com.julio.orderservice.dto.CreateOrderRequest;
import com.julio.orderservice.dto.OrderResponse;
import com.julio.orderservice.dto.OrderStatusHistoryResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface OrderService {
    Mono<OrderResponse> create(CreateOrderRequest request, String customerId, String traceId);
    Mono<OrderResponse> findById(Long id);
    Flux<OrderStatusHistoryResponse> findHistory(Long id);
    Mono<OrderResponse> cancel(Long id, String traceId);
    Mono<OrderResponse> reorder(Long id, String customerId, String traceId);
}
