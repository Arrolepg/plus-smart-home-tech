package ru.yandex.practicum.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.order.dto.CreateOrderRequest;
import ru.yandex.practicum.order.dto.OrderDto;
import ru.yandex.practicum.order.dto.OrderItemDto;
import ru.yandex.practicum.order.entity.Order;
import ru.yandex.practicum.order.entity.OrderItem;
import ru.yandex.practicum.order.entity.OrderStatus;
import ru.yandex.practicum.order.exception.NotFoundException;
import ru.yandex.practicum.order.mapper.OrderItemMapper;
import ru.yandex.practicum.order.mapper.OrderMapper;
import ru.yandex.practicum.order.repository.OrderItemRepository;
import ru.yandex.practicum.order.repository.OrderRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static java.util.stream.Collectors.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    @Override
    public List<OrderDto> findAll() {
        List<Order> orders = orderRepository.findAll();
        if (orders.isEmpty()) {
            return List.of();
        }
        List<Long> orderIds = extractOrderIds(orders);

        List<OrderItem> orderItems = orderItemRepository.findAllByOrderIdIn(orderIds);

        Map<Long, List<OrderItemDto>> orderItemsDtoMap = extractOrderItemsDtoMap(orderItems);

        return OrderMapper.toListOrderDto(orders, orderItemsDtoMap);
    }

    @Override
    public OrderDto findById(Long id) {
        Order order = findOrder(id);
        List<OrderItem> orderItems = orderItemRepository.findAllByOrderId(order.getId());

        return OrderMapper.toOrderDto(order, OrderItemMapper.toListOrderItemDto(orderItems));
    }

    @Override
    public List<OrderDto> findByEmail(String email) {
        List<Order> orders = orderRepository.findAllByCustomerEmail(email);
        if (orders.isEmpty()) {
            return List.of();
        }
        List<Long> orderIds = extractOrderIds(orders);

        List<OrderItem> orderItems = orderItemRepository.findAllByOrderIdIn(orderIds);
        Map<Long, List<OrderItemDto>> orderItemsDtoMap = extractOrderItemsDtoMap(orderItems);

        return OrderMapper.toListOrderDto(orders, orderItemsDtoMap);
    }

    @Override
    @Transactional
    public OrderDto create(CreateOrderRequest createOrderRequest) {
        Order order = OrderMapper.toOrder(createOrderRequest);
        List<OrderItem> orderItems = OrderItemMapper.toListOrderItem(createOrderRequest.items());

        fillOrder(order, orderItems);

        Order savedOrder = orderRepository.save(order);
        fillOrderItems(orderItems, order);

        List<OrderItem> savedOrderItems = orderItemRepository.saveAll(orderItems);

        return OrderMapper.toOrderDto(savedOrder, OrderItemMapper.toListOrderItemDto(savedOrderItems));
    }

    private void fillOrder(Order order, List<OrderItem> orderItems) {
        order.setStatus(OrderStatus.CREATED);

        BigDecimal orderPrice = calculateOrderPrice(orderItems);
        order.setPrice(orderPrice);
    }

    private BigDecimal calculateOrderPrice(List<OrderItem> orderItems) {
        return orderItems.stream()
                        .map(orderItem -> orderItem.getPrice()
                                .multiply(BigDecimal.valueOf(orderItem.getQuantity()))
                        )
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void fillOrderItems(List<OrderItem> orderItems, Order order) {
        orderItems.forEach(orderItem -> orderItem.setOrder(order));
    }

    private List<Long> extractOrderIds(List<Order> orders) {
        return orders.stream()
                .map(Order::getId)
                .toList();
    }

    private Map<Long, List<OrderItemDto>> extractOrderItemsDtoMap(List<OrderItem> orderItems) {
        return orderItems.stream()
                .collect(groupingBy(orderItem -> orderItem.getOrder().getId(),
                        mapping(OrderItemMapper::toOrderItemDto, toList())));
    }

    private Order findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(
                        () -> new NotFoundException("Заказ с id = " + id + " не найден")
                );
    }
}
