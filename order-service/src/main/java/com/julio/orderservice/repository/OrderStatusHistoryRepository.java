package com.julio.orderservice.repository;

import com.julio.orderservice.domain.OrderStatusHistory;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface OrderStatusHistoryRepository extends ReactiveCrudRepository<OrderStatusHistory, Long> {
    @Query("SELECT * FROM order_status_history " +
            "WHERE order_id = :orderId " +
            "ORDER BY changed_at ASC, id_history ASC")
    Flux<OrderStatusHistory> findHistoryByOrderId(Long orderId);
}
