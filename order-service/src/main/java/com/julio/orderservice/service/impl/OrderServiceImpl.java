package com.julio.orderservice.service.impl;

import com.julio.orderservice.client.InventoryClient;
import com.julio.orderservice.client.dto.InventoryReservationItem;
import com.julio.orderservice.client.dto.InventoryReservationRequest;
import com.julio.orderservice.domain.Order;
import com.julio.orderservice.domain.OrderStatus;
import com.julio.orderservice.domain.OrderStatusHistory;
import com.julio.orderservice.dto.CreateOrderRequest;
import com.julio.orderservice.dto.OrderItemRequest;
import com.julio.orderservice.dto.OrderResponse;
import com.julio.orderservice.dto.OrderStatusHistoryResponse;
import com.julio.orderservice.exception.*;
import com.julio.orderservice.mapper.OrderMapper;
import com.julio.orderservice.repository.OrderItemRepository;
import com.julio.orderservice.repository.OrderRepository;
import com.julio.orderservice.repository.OrderStatusHistoryRepository;
import com.julio.orderservice.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final InventoryClient inventoryClient;
    private final OrderMapper orderMapper;
    private final TransactionalOperator transactionalOperator;

    @Override
    public Mono<OrderResponse> create(CreateOrderRequest request, String customerId, String traceId) {
        InventoryReservationRequest reservation = toReservation(request.items());
        return createPendingOrder(request, customerId, traceId)
                .flatMap(order -> inventoryClient.reserve(reservation)
                        .then(Mono.defer(() -> changeStatus(order, OrderStatus.CONFIRMED, "Stock reservado", traceId)))
                        .onErrorResume(this::isRejectedByInventory, ex ->
                                changeStatus(order, OrderStatus.FAILED, ex.getMessage(), traceId)
                                        .then(Mono.error(ex))))
                .flatMap(this::toResponse);
    }

    private Mono<Order> createPendingOrder(CreateOrderRequest request, String customerId, String traceId) {
        Order order = Order.builder()
                .customerId(customerId)
                .status(OrderStatus.PENDING)
                .build();

        return orderRepository.save(order)
                .flatMap(saved -> orderItemRepository.saveAll(
                                request.items().stream()
                                        .map(item -> orderMapper.toOrderItem(item, saved.getIdOrder()))
                                        .toList())
                        .then(saveHistory(saved.getIdOrder(), null, OrderStatus.PENDING, "Pedido creado", traceId))
                        .thenReturn(saved))
                .as(transactionalOperator::transactional);
    }

    private boolean isRejectedByInventory(Throwable ex) {
        return ex instanceof StockInsufficientException || ex instanceof ProductNotFoundException;
    }

    @Override
    public Mono<OrderResponse> findById(Long id) {
        return findOrder(id).flatMap(this::toResponse);
    }

    @Override
    public Flux<OrderStatusHistoryResponse> findHistory(Long id) {
        return findOrder(id)
                .thenMany(historyRepository.findHistoryByOrderId(id))
                .map(orderMapper::toHistoryResponse);
    }

    @Override
    public Mono<OrderResponse> cancel(Long id, String traceId) {
        return findOrder(id)
                .flatMap(order -> {
                    OrderStatus previous = order.getStatus();
                    return changeStatus(order, OrderStatus.CANCELLED, "Cancelado por el cliente", traceId)
                            .flatMap(cancelled -> previous == OrderStatus.CONFIRMED
                                    ? releaseStock(id).thenReturn(cancelled)
                                    : Mono.just(cancelled));
                })
                .flatMap(this::toResponse);
    }

    // El pedido original solo se lee: create genera uno nuevo y vuelve a validar el stock
    @Override
    public Mono<OrderResponse> reorder(Long id, String customerId, String traceId) {
        return findOwnedOrder(id, customerId)
                .flatMap(this::requireConfirmed)
                .flatMap(original -> toCreateRequest(original.getIdOrder()))
                .doOnNext(request -> log.info("Repitiendo el pedido {}", id))
                .flatMap(request -> create(request, customerId, traceId));
    }

    private Mono<Order> requireConfirmed(Order order) {
        return order.getStatus() == OrderStatus.CONFIRMED
                ? Mono.just(order)
                : Mono.error(new OrderNotReorderableException(order.getIdOrder(), order.getStatus()));
    }

    private Mono<CreateOrderRequest> toCreateRequest(Long orderId) {
        return orderItemRepository.findByOrderId(orderId)
                .map(item -> new OrderItemRequest(item.getProductId(), item.getQuantity()))
                .collectList()
                .map(CreateOrderRequest::new);
    }

    private Mono<Void> releaseStock(Long orderId) {
        return orderItemRepository.findByOrderId(orderId)
                .map(item -> new InventoryReservationItem(item.getProductId(), item.getQuantity()))
                .collectList()
                .flatMap(items -> inventoryClient.release(new InventoryReservationRequest(items)));
    }

    private Mono<Order> changeStatus(Order order, OrderStatus newStatus, String reason, String traceId) {
        OrderStatus current = order.getStatus();
        if (!current.canTransitionTo(newStatus)) {
            return Mono.error(new InvalidStateTransitionException(order.getIdOrder(), current, newStatus));
        }
        order.setStatus(newStatus);
        return orderRepository.save(order)
                .onErrorMap(OptimisticLockingFailureException.class,
                        ex -> new OrderConflictException(order.getIdOrder()))
                .flatMap(saved -> saveHistory(saved.getIdOrder(), current, newStatus, reason, traceId)
                        .thenReturn(saved))
                .as(transactionalOperator::transactional);
    }

    private Mono<OrderStatusHistory> saveHistory(Long orderId, OrderStatus from, OrderStatus to,
                                                 String reason, String traceId) {
        return historyRepository.save(OrderStatusHistory.builder()
                .orderId(orderId)
                .fromStatus(from)
                .toStatus(to)
                .reason(reason)
                .traceId(traceId)
                .build());
    }

    private Mono<Order> findOrder(Long id) {
        return orderRepository.findById(id)
                .switchIfEmpty(Mono.error(() -> new OrderNotFoundException(id)));
    }

    private Mono<Order> findOwnedOrder(Long id, String customerId) {
        return findOrder(id)
                .filter(order -> customerId.equals(order.getCustomerId()))
                .switchIfEmpty(Mono.error(() -> new OrderNotFoundException(id)));
    }

    private Mono<OrderResponse> toResponse(Order order) {
        return orderItemRepository.findByOrderId(order.getIdOrder())
                .collectList()
                .map(items -> orderMapper.toOrderResponse(order, items));
    }

    private InventoryReservationRequest toReservation(List<OrderItemRequest> items) {
        return new InventoryReservationRequest(items.stream()
                .map(item -> new InventoryReservationItem(item.productId(), item.quantity()))
                .toList());
    }

}
