package com.julio.orderservice.domain;

import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "order_status_history")
public class OrderStatusHistory {
    @Id
    @Column("id_history")
    private Long idHistory;
    private Long orderId;
    private OrderStatus fromStatus;
    private OrderStatus toStatus;
    private String reason;
    private String traceId;
    @CreatedDate
    private Instant changedAt;
}
