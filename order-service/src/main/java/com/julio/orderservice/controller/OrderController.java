package com.julio.orderservice.controller;

import com.julio.orderservice.dto.CreateOrderRequest;
import com.julio.orderservice.dto.OrderResponse;
import com.julio.orderservice.dto.OrderStatusHistoryResponse;
import com.julio.orderservice.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("api/v1/orders")
@RequiredArgsConstructor
public class OrderController {
    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    private final OrderService orderService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<OrderResponse> create(@Valid @RequestBody CreateOrderRequest request,
                                      @AuthenticationPrincipal Jwt jwt,
                                      @RequestHeader(value = TRACE_ID_HEADER, required = false) String traceId) {
        return orderService.create(request, jwt.getSubject(), traceId);
    }

    @GetMapping("/{id}")
    public Mono<OrderResponse> findById(@PathVariable Long id) {
        return orderService.findById(id);
    }

    @GetMapping("/{id}/history")
    public Flux<OrderStatusHistoryResponse> findHistory(@PathVariable Long id) {
        return orderService.findHistory(id);
    }

    @PatchMapping("/{id}/cancel")
    public Mono<OrderResponse> cancel(@PathVariable Long id,
                                      @RequestHeader(value = TRACE_ID_HEADER, required = false) String traceId) {
        return orderService.cancel(id, traceId);
    }

    @PostMapping("/{id}/reorder")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<OrderResponse> reorder(@PathVariable Long id,
                                       @AuthenticationPrincipal Jwt jwt,
                                       @RequestHeader(value = TRACE_ID_HEADER, required = false) String traceId) {
        return orderService.reorder(id, jwt.getSubject(), traceId);
    }

}
