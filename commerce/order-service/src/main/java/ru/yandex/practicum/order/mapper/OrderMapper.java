package ru.yandex.practicum.order.mapper;

import lombok.experimental.UtilityClass;
import ru.yandex.practicum.order.dto.CreateOrderRequest;
import ru.yandex.practicum.order.dto.OrderDto;
import ru.yandex.practicum.order.dto.OrderItemDto;
import ru.yandex.practicum.order.entity.Order;

import java.util.List;
import java.util.Map;

@UtilityClass
public class OrderMapper {
    public Order toOrder(CreateOrderRequest createOrderRequest) {
        return Order.builder()
                .customerName(createOrderRequest.customerName())
                .customerEmail(createOrderRequest.customerEmail())
                .build();
    }

    public OrderDto toOrderDto(Order order, List<OrderItemDto> orderItems) {
        return OrderDto.builder()
                .id(order.getId())
                .customerName(order.getCustomerName())
                .customerEmail(order.getCustomerEmail())
                .status(order.getStatus().name())
                .statusDetails(order.getStatus().getDetails())
                .totalPrice(order.getPrice())
                .createdAt(order.getCreatedAt())
                .items(orderItems)
                .build();
    }

    public List<OrderDto> toListOrderDto(List<Order> orders, Map<Long, List<OrderItemDto>> orderItemsMap) {
        return orders.stream()
                .map(order -> OrderMapper.toOrderDto(
                        order,
                        orderItemsMap.getOrDefault(order.getId(), List.of()))
                )
                .toList();
    }
}
