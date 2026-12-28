package ru.yandex.practicum.order.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.order.dto.CreateOrderRequest;
import ru.yandex.practicum.order.dto.OrderDto;
import ru.yandex.practicum.order.dto.OrderItemRequest;
import ru.yandex.practicum.order.entity.Order;
import ru.yandex.practicum.order.entity.OrderItem;
import ru.yandex.practicum.order.entity.OrderStatus;
import ru.yandex.practicum.order.exception.NotFoundException;
import ru.yandex.practicum.order.repository.OrderItemRepository;
import ru.yandex.practicum.order.repository.OrderRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class OrderServiceImplUnitTest {
    private static final Long ORDER_ID = 1L;
    private static final Long PRODUCT_ID = 100L;
    private static final String CUSTOMER_NAME = "Customer";
    private static final String CUSTOMER_EMAIL = "customer@example.com";
    private static final BigDecimal ITEM_PRICE = new BigDecimal("50.00");

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @InjectMocks
    private OrderServiceImpl orderService;

    @Test
    public void testFindAll() {
        Order order = createOrder(ORDER_ID, CUSTOMER_EMAIL);
        OrderItem item = createOrderItem(10L, order);
        when(orderRepository.findAll()).thenReturn(List.of(order));
        when(orderItemRepository.findAllByOrderIdIn(List.of(ORDER_ID)))
                .thenReturn(List.of(item));

        List<OrderDto> result = orderService.findAll();

        assertAll(
                () -> assertThat(result).hasSize(1),
                () -> {
                    assertNotNull(result);
                    assertThat(result.getFirst().id()).isEqualTo(ORDER_ID);
                    assertThat(result.getFirst().items()).hasSize(1);
                }
        );

        verify(orderRepository).findAll();
        verify(orderItemRepository).findAllByOrderIdIn(List.of(ORDER_ID));
    }

    @Test
    public void testFindAllEmpty() {
        when(orderRepository.findAll()).thenReturn(List.of());

        List<OrderDto> result = orderService.findAll();

        assertThat(result).isEmpty();
        verify(orderRepository).findAll();
        verifyNoInteractions(orderItemRepository);
    }

    @Test
    public void testFindAllGroupsItemsByOrder() {
        Order first = createOrder(ORDER_ID, "first@example.com");
        Order second = createOrder(ORDER_ID + 1, "second@example.com");
        OrderItem firstItem = createOrderItem(10L, first);
        OrderItem secondItem = createOrderItem(11L, second);

        when(orderRepository.findAll()).thenReturn(List.of(first, second));
        when(orderItemRepository.findAllByOrderIdIn(List.of(ORDER_ID, ORDER_ID + 1)))
                .thenReturn(List.of(firstItem, secondItem));

        List<OrderDto> result = orderService.findAll();

        assertAll(
                () -> {
                    assertNotNull(result);
                    assertThat(result).hasSize(2);
                    assertThat(result.getFirst().items()).hasSize(1);
                    assertThat(result.get(1).items()).hasSize(1);
                }
        );
    }

    @Test
    public void testFindByIdWithCorrectParam() {
        Order order = createOrder(ORDER_ID, CUSTOMER_EMAIL);
        OrderItem item = createOrderItem(10L, order);
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.of(order));
        when(orderItemRepository.findAllByOrderId(ORDER_ID)).thenReturn(List.of(item));

        OrderDto result = orderService.findById(ORDER_ID);

        assertAll(
                () -> assertThat(result.id()).isEqualTo(ORDER_ID),
                () -> assertThat(result.customerEmail()).isEqualTo(CUSTOMER_EMAIL),
                () -> assertThat(result.items()).hasSize(1)
        );

        verify(orderRepository).findById(ORDER_ID);
        verify(orderItemRepository).findAllByOrderId(ORDER_ID);
    }

    @Test
    public void testFindByIdNotFound() {
        when(orderRepository.findById(ORDER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.findById(ORDER_ID))
                .isInstanceOf(NotFoundException.class);

        verify(orderRepository).findById(ORDER_ID);
        verifyNoInteractions(orderItemRepository);
    }

    @Test
    public void testFindByEmailWithCorrectParam() {
        Order order = createOrder(ORDER_ID, CUSTOMER_EMAIL);
        OrderItem item = createOrderItem(10L, order);
        when(orderRepository.findAllByCustomerEmail(CUSTOMER_EMAIL)).thenReturn(List.of(order));
        when(orderItemRepository.findAllByOrderIdIn(List.of(ORDER_ID)))
                .thenReturn(List.of(item));

        List<OrderDto> result = orderService.findByEmail(CUSTOMER_EMAIL);

        assertAll(
                () -> {
                    assertNotNull(result);
                    assertThat(result).hasSize(1);
                    assertThat(result.getFirst().customerEmail()).isEqualTo(CUSTOMER_EMAIL);
                }
        );

        verify(orderRepository).findAllByCustomerEmail(CUSTOMER_EMAIL);
        verify(orderItemRepository).findAllByOrderIdIn(List.of(ORDER_ID));
    }

    @Test
    public void testFindByEmailWithMultipleOrders() {
        Order first = createOrder(ORDER_ID, CUSTOMER_EMAIL);
        Order second = createOrder(ORDER_ID + 1, CUSTOMER_EMAIL);
        OrderItem firstItem = createOrderItem(10L, first);
        OrderItem secondItem = createOrderItem(11L, second);

        when(orderRepository.findAllByCustomerEmail(CUSTOMER_EMAIL))
                .thenReturn(List.of(first, second));
        when(orderItemRepository.findAllByOrderIdIn(List.of(ORDER_ID, ORDER_ID + 1)))
                .thenReturn(List.of(firstItem, secondItem));

        List<OrderDto> result = orderService.findByEmail(CUSTOMER_EMAIL);

        assertAll(
                () -> {
                    assertNotNull(result);
                    assertThat(result).hasSize(2);
                    assertThat(result.getFirst().items()).hasSize(1);
                    assertThat(result.get(1).items()).hasSize(1);
                }
        );
    }

    @Test
    public void testFindByEmailEmpty() {
        when(orderRepository.findAllByCustomerEmail(CUSTOMER_EMAIL)).thenReturn(List.of());

        List<OrderDto> result = orderService.findByEmail(CUSTOMER_EMAIL);

        assertThat(result).isEmpty();
        verify(orderRepository).findAllByCustomerEmail(CUSTOMER_EMAIL);
        verifyNoInteractions(orderItemRepository);
    }

    @Test
    public void testCreateWithCorrectFields() {
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(ORDER_ID);
            return o;
        });
        when(orderItemRepository.saveAll(anyList())).thenAnswer(inv -> {
            List<OrderItem> items = inv.getArgument(0);
            for (int i = 0; i < items.size(); i++) {
                items.get(i).setId(100L + i);
            }
            return items;
        });

        CreateOrderRequest request = new CreateOrderRequest(
                CUSTOMER_NAME,
                CUSTOMER_EMAIL,
                List.of(
                        new OrderItemRequest(PRODUCT_ID, "Product 1", 2, ITEM_PRICE),
                        new OrderItemRequest(PRODUCT_ID + 1, "Product 2", 3, ITEM_PRICE)
                ));

        OrderDto result = orderService.create(request);

        assertAll(
                () -> assertThat(result.id()).isEqualTo(ORDER_ID),
                () -> assertThat(result.customerName()).isEqualTo(CUSTOMER_NAME),
                () -> assertThat(result.customerEmail()).isEqualTo(CUSTOMER_EMAIL),
                () -> assertThat(result.status()).isEqualTo("CREATED"),
                () -> assertThat(result.totalPrice())
                        .isEqualByComparingTo(new BigDecimal("250.00")),
                () -> assertThat(result.items()).hasSize(2)
        );

        verify(orderRepository).save(any(Order.class));
        verify(orderItemRepository).saveAll(anyList());
    }

    @Test
    public void testCreateSetsStatusCreated() {
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(ORDER_ID);
            return o;
        });
        when(orderItemRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        CreateOrderRequest request = new CreateOrderRequest(
                CUSTOMER_NAME,
                CUSTOMER_EMAIL,
                List.of(new OrderItemRequest(PRODUCT_ID, "Product", 1, ITEM_PRICE)));

        orderService.create(request);

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());

        assertThat(captor.getValue().getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    @Test
    public void testCreateSetsItemsOrderReference() {
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(ORDER_ID);
            return o;
        });
        when(orderItemRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        CreateOrderRequest request = new CreateOrderRequest(
                CUSTOMER_NAME,
                CUSTOMER_EMAIL,
                List.of(new OrderItemRequest(PRODUCT_ID, "Product", 1, ITEM_PRICE)));

        orderService.create(request);

        ArgumentCaptor<List<OrderItem>> captor = ArgumentCaptor.forClass(List.class);
        verify(orderItemRepository).saveAll(captor.capture());

        assertThat(captor.getValue()).hasSize(1);
        assertThat(captor.getValue().getFirst().getOrder()).isNotNull();
        assertThat(captor.getValue().getFirst().getOrder().getId()).isEqualTo(ORDER_ID);
    }

    @Test
    public void testCreateWithDifferentEmailsCreatesBoth() {
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(ORDER_ID);
            return o;
        });
        when(orderItemRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        CreateOrderRequest first = new CreateOrderRequest(
                CUSTOMER_NAME, "first@example.com",
                List.of(new OrderItemRequest(PRODUCT_ID, "P", 1, ITEM_PRICE)));
        CreateOrderRequest second = new CreateOrderRequest(
                CUSTOMER_NAME, "second@example.com",
                List.of(new OrderItemRequest(PRODUCT_ID, "P", 1, ITEM_PRICE)));

        orderService.create(first);
        orderService.create(second);

        verify(orderRepository, times(2)).save(any(Order.class));
        verify(orderItemRepository, times(2)).saveAll(anyList());
    }

    private Order createOrder(Long id, String email) {
        return Order.builder()
                .id(id)
                .customerName(CUSTOMER_NAME)
                .customerEmail(email)
                .status(OrderStatus.CREATED)
                .price(ITEM_PRICE)
                .createdAt(LocalDateTime.now())
                .build();
    }

    private OrderItem createOrderItem(Long id, Order order) {
        return OrderItem.builder()
                .id(id)
                .order(order)
                .productId(PRODUCT_ID)
                .productName("Product")
                .quantity(1)
                .price(ITEM_PRICE)
                .build();
    }
}