package com.julio.orderservice.service.impl;

import com.julio.orderservice.client.InventoryClient;
import com.julio.orderservice.client.dto.InventoryReservationItem;
import com.julio.orderservice.client.dto.InventoryReservationRequest;
import com.julio.orderservice.domain.Order;
import com.julio.orderservice.domain.OrderItem;
import com.julio.orderservice.domain.OrderStatus;
import com.julio.orderservice.domain.OrderStatusHistory;
import com.julio.orderservice.dto.CreateOrderRequest;
import com.julio.orderservice.dto.OrderItemRequest;
import com.julio.orderservice.exception.InvalidStateTransitionException;
import com.julio.orderservice.exception.OrderNotFoundException;
import com.julio.orderservice.exception.OrderNotReorderableException;
import com.julio.orderservice.exception.StockInsufficientException;
import com.julio.orderservice.mapper.OrderMapper;
import com.julio.orderservice.mapper.OrderMapperImpl;
import com.julio.orderservice.repository.OrderItemRepository;
import com.julio.orderservice.repository.OrderRepository;
import com.julio.orderservice.repository.OrderStatusHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.*;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.assertj.core.api.Assertions.assertThat;

import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
public class OrderServiceImplTest {
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private OrderStatusHistoryRepository historyRepository;
    @Mock
    private InventoryClient inventoryClient;
    @Mock
    private TransactionalOperator transactionalOperator;
    @Spy
    private OrderMapper orderMapper = new OrderMapperImpl();

    @InjectMocks
    private OrderServiceImpl orderService;
    private static final Long ORDER_ID = 1L;
    private static final Long ORIGINAL_ID = 5L;

    @BeforeEach
    void setUp() {
        lenient().when(transactionalOperator.transactional(ArgumentMatchers.<Mono<Object>>any()))
                .thenAnswer(inv -> inv.getArgument(0));

    }

    private void stubOrderSave() {
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order order = inv.getArgument(0);
            if (order.getIdOrder() == null) order.setIdOrder(ORDER_ID);
            return Mono.just(order);
        });
    }

    private void stubHistorySave() {
        when(historyRepository.save(any(OrderStatusHistory.class)))
                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));
    }

    private OrderItem item() {
        return OrderItem.builder()
                .idOrderItem(1L)
                .orderId(ORDER_ID)
                .productId(1L)
                .quantity(2)
                .build();
    }

    private Order stubOriginalOrder(OrderStatus status) {
        Order original = Order.builder()
                .idOrder(ORIGINAL_ID)
                .customerId("user-1")
                .status(status)
                .build();
        when(orderRepository.findById(ORIGINAL_ID)).thenReturn(Mono.just(original));
        return original;
    }

    private void stubOriginalItems() {
        when(orderItemRepository.findByOrderId(ORIGINAL_ID)).thenReturn(Flux.just(
                OrderItem.builder().idOrderItem(10L).orderId(ORIGINAL_ID).productId(1L).quantity(2).build(),
                OrderItem.builder().idOrderItem(11L).orderId(ORIGINAL_ID).productId(2L).quantity(3).build()));
    }

    // TESTS
    @Test
    void createWithStockConfirmsOrder() {
        CreateOrderRequest request = new CreateOrderRequest(List.of(new OrderItemRequest(1L, 2)));
        stubOrderSave();
        stubHistorySave();
        when(orderItemRepository.saveAll(anyIterable()))
                .thenAnswer(inv -> Flux.fromIterable(inv.<Iterable<OrderItem>>getArgument(0)));
        when(inventoryClient.reserve(any())).thenReturn(Mono.empty());
        when(orderItemRepository.findByOrderId(ORDER_ID)).thenReturn(Flux.just(item()));

        StepVerifier.create(orderService.create(request, "user-1", "trace-1"))
                .assertNext(response -> {
                    assertThat(response.idOrder()).isEqualTo(ORDER_ID);
                    assertThat(response.status()).isEqualTo(OrderStatus.CONFIRMED);
                    assertThat(response.items()).hasSize(1);
                })
                .verifyComplete();

        verify(inventoryClient).reserve(any());
        verify(historyRepository, times(2)).save(any());   // PENDING y CONFIRMED
    }

    @Test
    void createWithoutStockMarksFailed() {
        CreateOrderRequest request = new CreateOrderRequest(List.of(new OrderItemRequest(1L, 2)));
        stubOrderSave();
        stubHistorySave();
        when(orderItemRepository.saveAll(anyIterable()))
                .thenAnswer(inv -> Flux.fromIterable(inv.<Iterable<OrderItem>>getArgument(0)));
        when(inventoryClient.reserve(any()))
                .thenReturn(Mono.error(new StockInsufficientException("Stock insuficiente")));
        StepVerifier.create(orderService.create(request, "user-1", "trace-1"))
                .expectError(StockInsufficientException.class)
                .verify();
        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository, times(2)).save(captor.capture());
        verify(historyRepository, times(2)).save(any());
        assertThat(captor.getValue().getStatus()).isEqualTo(OrderStatus.FAILED);
    }

    @Test
    void cancelConfirmedReleasesStock() {
        Order order = Order.builder()
                .idOrder(ORDER_ID)
                .customerId("user-1")
                .status(OrderStatus.CONFIRMED)
                .build();
        when(orderRepository.findById(ORDER_ID)).thenReturn(Mono.just(order));
        stubOrderSave();
        stubHistorySave();
        when(orderItemRepository.findByOrderId(ORDER_ID)).thenReturn(Flux.just(item()));
        when(inventoryClient.release(any())).thenReturn(Mono.empty());

        StepVerifier.create(orderService.cancel(ORDER_ID, "trace-1"))
                .assertNext(response -> assertThat(response.status()).isEqualTo(OrderStatus.CANCELLED))
                .verifyComplete();

        verify(inventoryClient).release(any());
        verify(historyRepository).save(any());
    }

    @Test
    void cancelAlreadyCancelledThrowsInvalidTransition() {
        Order order = Order.builder()
                .idOrder(ORDER_ID)
                .customerId("user-1")
                .status(OrderStatus.CANCELLED)
                .build();
        when(orderRepository.findById(ORDER_ID)).thenReturn(Mono.just(order));

        StepVerifier.create(orderService.cancel(ORDER_ID, "trace-1"))
                .expectError(InvalidStateTransitionException.class)
                .verify();

        verify(orderRepository, never()).save(any());
        verifyNoInteractions(inventoryClient, historyRepository);
    }

    @Test
    void reorderConfirmedCreatesNewOrderWithSameItems() {
        Order original = stubOriginalOrder(OrderStatus.CONFIRMED);
        stubOriginalItems();
        stubOrderSave();
        stubHistorySave();
        List<OrderItem> savedItems = new ArrayList<>();
        when(orderItemRepository.saveAll(anyIterable())).thenAnswer(inv -> {
            inv.<Iterable<OrderItem>>getArgument(0).forEach(savedItems::add);
            return Flux.fromIterable(savedItems);
        });
        when(orderItemRepository.findByOrderId(ORDER_ID)).thenAnswer(inv -> Flux.fromIterable(savedItems));
        when(inventoryClient.reserve(any())).thenReturn(Mono.empty());

        StepVerifier.create(orderService.reorder(ORIGINAL_ID, "user-1", "trace-2"))
                .assertNext(response -> {
                    assertThat(response.idOrder()).isEqualTo(ORDER_ID);
                    assertThat(response.customerId()).isEqualTo("user-1");
                    assertThat(response.status()).isEqualTo(OrderStatus.CONFIRMED);
                    assertThat(response.items()).hasSize(2);
                })
                .verifyComplete();

        // El stock se valida otra vez, con los mismos productos y cantidades
        verify(inventoryClient).reserve(new InventoryReservationRequest(List.of(
                new InventoryReservationItem(1L, 2),
                new InventoryReservationItem(2L, 3))));
        assertThat(savedItems).allMatch(item -> item.getOrderId().equals(ORDER_ID));

        // Historial del pedido nuevo (PENDING y CONFIRMED) con el traceId de esta petición
        ArgumentCaptor<OrderStatusHistory> history = ArgumentCaptor.forClass(OrderStatusHistory.class);
        verify(historyRepository, times(2)).save(history.capture());
        assertThat(history.getAllValues())
                .allMatch(entry -> entry.getOrderId().equals(ORDER_ID) && entry.getTraceId().equals("trace-2"));

        assertOriginalNotModified(original);
    }

    @Test
    void reorderWithoutStockMarksOnlyNewOrderAsFailed() {
        Order original = stubOriginalOrder(OrderStatus.CONFIRMED);
        stubOriginalItems();
        stubOrderSave();
        stubHistorySave();
        when(orderItemRepository.saveAll(anyIterable()))
                .thenAnswer(inv -> Flux.fromIterable(inv.<Iterable<OrderItem>>getArgument(0)));
        when(inventoryClient.reserve(any()))
                .thenReturn(Mono.error(new StockInsufficientException("Stock insuficiente")));

        StepVerifier.create(orderService.reorder(ORIGINAL_ID, "user-1", "trace-2"))
                .expectError(StockInsufficientException.class)
                .verify();

        Order created = assertOriginalNotModified(original);
        assertThat(created.getStatus()).isEqualTo(OrderStatus.FAILED);
    }

    @ParameterizedTest
    @EnumSource(value = OrderStatus.class, names = "CONFIRMED", mode = EnumSource.Mode.EXCLUDE)
    void reorderNotConfirmedThrowsNotReorderable(OrderStatus status) {
        stubOriginalOrder(status);

        StepVerifier.create(orderService.reorder(ORIGINAL_ID, "user-1", "trace-2"))
                .expectError(OrderNotReorderableException.class)
                .verify();

        verify(orderRepository, never()).save(any());
        verifyNoInteractions(inventoryClient, historyRepository, orderItemRepository);
    }

    @Test
    void reorderFromAnotherCustomerThrowsOrderNotFound() {
        stubOriginalOrder(OrderStatus.CONFIRMED);

        StepVerifier.create(orderService.reorder(ORIGINAL_ID, "user-2", "trace-2"))
                .expectError(OrderNotFoundException.class)
                .verify();

        verify(orderRepository, never()).save(any());
        verifyNoInteractions(inventoryClient, historyRepository, orderItemRepository);
    }

    // Los dos guardados (PENDING y estado final) son del pedido nuevo; devuelve ese pedido
    private Order assertOriginalNotModified(Order original) {
        ArgumentCaptor<Order> saved = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository, times(2)).save(saved.capture());
        assertThat(saved.getAllValues()).allMatch(order -> order.getIdOrder().equals(ORDER_ID));
        assertThat(original.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        return saved.getValue();
    }

    @Test
    void findByIdNotFoundThrowsOrderNotFound() {
        when(orderRepository.findById(999L)).thenReturn(Mono.empty());

        StepVerifier.create(orderService.findById(999L))
                .expectError(OrderNotFoundException.class)
                .verify();
    }
}


