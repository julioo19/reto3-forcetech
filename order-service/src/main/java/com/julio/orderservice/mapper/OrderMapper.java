package com.julio.orderservice.mapper;

import com.julio.orderservice.domain.Order;
import com.julio.orderservice.domain.OrderItem;
import com.julio.orderservice.domain.OrderStatusHistory;
import com.julio.orderservice.dto.*;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface OrderMapper {
    OrderResponse toOrderResponse(Order order, List<OrderItem> items);
    OrderItemResponse toOrderItemResponse(OrderItem orderItem);
    OrderStatusHistoryResponse toHistoryResponse(OrderStatusHistory history);
    @Mapping(target = "idOrderItem", ignore = true)
    OrderItem toOrderItem(OrderItemRequest orderItemRequest, Long orderId);
}
