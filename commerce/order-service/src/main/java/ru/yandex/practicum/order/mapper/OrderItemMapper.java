package ru.yandex.practicum.order.mapper;

import lombok.experimental.UtilityClass;
import ru.yandex.practicum.order.dto.OrderItemDto;
import ru.yandex.practicum.order.dto.OrderItemRequest;
import ru.yandex.practicum.order.entity.OrderItem;

import java.util.List;

@UtilityClass
public class OrderItemMapper {
    public List<OrderItem> toListOrderItem(List<OrderItemRequest> orderItemRequests) {
        return orderItemRequests.stream()
                .map(OrderItemMapper::toOrderItem)
                .toList();
    }

    public OrderItemDto toOrderItemDto(OrderItem orderItem) {
        return OrderItemDto.builder()
                .id(orderItem.getId())
                .productId(orderItem.getProductId())
                .productName(orderItem.getProductName())
                .quantity(orderItem.getQuantity())
                .price(orderItem.getPrice())
                .build();
    }

    public List<OrderItemDto> toListOrderItemDto(List<OrderItem> orderItems) {
        return orderItems.stream()
                .map(OrderItemMapper::toOrderItemDto)
                .toList();
    }

    private OrderItem toOrderItem(OrderItemRequest orderItemRequest) {
        return OrderItem.builder()
                .productId(orderItemRequest.productId())
                .productName(orderItemRequest.productName())
                .quantity(orderItemRequest.quantity())
                .price(orderItemRequest.price())
                .build();
    }
}
