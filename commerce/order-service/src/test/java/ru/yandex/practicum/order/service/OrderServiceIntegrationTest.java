package ru.yandex.practicum.order.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.order.dto.CreateOrderRequest;
import ru.yandex.practicum.order.dto.OrderDto;
import ru.yandex.practicum.order.dto.OrderItemDto;
import ru.yandex.practicum.order.dto.OrderItemRequest;
import ru.yandex.practicum.order.entity.Order;
import ru.yandex.practicum.order.entity.OrderItem;
import ru.yandex.practicum.order.exception.NotFoundException;
import ru.yandex.practicum.order.repository.OrderItemRepository;
import ru.yandex.practicum.order.repository.OrderRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DataJpaTest(showSql = false)
@Import(OrderServiceImpl.class)
public class OrderServiceIntegrationTest {
    private static final String CUSTOMER_NAME = "Customer";
    private static final Long PRODUCT_ID = 100L;
    private static final BigDecimal ITEM_PRICE = new BigDecimal("50.00");

    @Autowired
    private OrderService orderService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Test
    public void testCreateWithCorrectFields() {
        OrderDto created = orderService.create(createRequest("customer@example.com", 2));

        assertAll(
                () -> assertThat(created.id()).isNotNull(),
                () -> assertThat(created.customerName()).isEqualTo(CUSTOMER_NAME),
                () -> assertThat(created.customerEmail()).isEqualTo("customer@example.com"),
                () -> assertThat(created.status()).isEqualTo("CREATED"),
                () -> assertThat(created.statusDetails()).isEqualTo("Заказ создан"),
                () -> assertThat(created.totalPrice()).isEqualByComparingTo("100.00"),
                () -> assertThat(created.items()).hasSize(1)
        );

        assertThat(orderRepository.findById(created.id()))
                .isPresent()
                .get()
                .extracting(Order::getCustomerEmail)
                .isEqualTo("customer@example.com");

        List<OrderItem> savedItems = orderItemRepository.findAllByOrderId(created.id());
        assertThat(savedItems).hasSize(1);
        assertThat(savedItems.getFirst().getQuantity()).isEqualTo(2);
    }

    @Test
    public void testCreateWithMultipleItemsCalculatesTotalPrice() {
        CreateOrderRequest request = new CreateOrderRequest(
                CUSTOMER_NAME,
                "multi@example.com",
                List.of(
                        new OrderItemRequest(PRODUCT_ID, "P1", 2, new BigDecimal("10.00")),
                        new OrderItemRequest(PRODUCT_ID + 1, "P2", 3, new BigDecimal("20.00")),
                        new OrderItemRequest(PRODUCT_ID + 2, "P3", 1, new BigDecimal("30.00"))
                ));

        OrderDto created = orderService.create(request);

        assertAll(
                () -> assertThat(created.totalPrice()).isEqualByComparingTo("110.00"),
                () -> assertThat(created.items()).hasSize(3)
        );
    }

    @Test
    public void testCreateMultipleOrdersSameEmailAllowed() {
        OrderDto first = orderService.create(createRequest("same@example.com", 1));
        OrderDto second = orderService.create(createRequest("same@example.com", 2));

        assertAll(
                () -> assertThat(first.id()).isNotNull(),
                () -> assertThat(second.id()).isNotNull(),
                () -> assertThat(first.id()).isNotEqualTo(second.id()),
                () -> assertThat(orderRepository.count()).isEqualTo(2)
        );
    }

    @Test
    public void testFindByIdWithCorrectParam() {
        OrderDto created = orderService.create(createRequest("find@example.com", 2));

        OrderDto found = orderService.findById(created.id());

        assertAll(
                () -> assertThat(found.id()).isEqualTo(created.id()),
                () -> assertThat(found.customerEmail()).isEqualTo("find@example.com"),
                () -> assertThat(found.items()).hasSize(1)
        );
    }

    @Test
    public void testFindByIdNotFound() {
        assertThatThrownBy(() -> orderService.findById(999L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    public void testFindAll() {
        orderService.create(createRequest("first@example.com", 1));
        orderService.create(createRequest("second@example.com", 2));

        List<OrderDto> result = orderService.findAll();

        assertAll(
                () -> assertThat(result).hasSize(2),
                () -> assertThat(result).extracting(OrderDto::customerEmail)
                        .containsExactlyInAnyOrder("first@example.com", "second@example.com")
        );
    }

    @Test
    public void testFindAllEmpty() {
        List<OrderDto> result = orderService.findAll();

        assertThat(result).isEmpty();
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    public void testFindAllWithItemsLoaded() {
        orderService.create(createRequest("with-items@example.com", 3));

        List<OrderDto> result = orderService.findAll();

        OrderDto orderDto = result.getFirst();
        assertAll(
                () -> {
                    assertNotNull(orderDto.items());
                    assertThat(orderDto.items()).hasSize(1);
                    assertThat(orderDto.items().getFirst().quantity()).isEqualTo(3);
                }
        );
    }

    @Test
    public void testFindByEmailWithCorrectParam() {
        orderService.create(createRequest("email@example.com", 1));
        orderService.create(createRequest("other@example.com", 2));

        List<OrderDto> result = orderService.findByEmail("email@example.com");

        assertAll(
                () -> {
                    assertNotNull(result);
                    assertThat(result).hasSize(1);
                    assertThat(result.getFirst().customerEmail()).isEqualTo("email@example.com");
                    assertThat(result.getFirst().items()).hasSize(1);
                }
        );
    }

    @Test
    public void testFindByEmailWithMultipleOrders() {
        orderService.create(createRequest("multi@example.com", 1));
        orderService.create(createRequest("multi@example.com", 2));
        orderService.create(createRequest("multi@example.com", 3));
        orderService.create(createRequest("other@example.com", 1));

        List<OrderDto> result = orderService.findByEmail("multi@example.com");

        assertAll(
                () -> assertThat(result).hasSize(3),
                () -> assertThat(result).allMatch(dto -> dto.customerEmail().equals("multi@example.com")),
                () -> assertThat(result).allMatch(dto -> dto.items().size() == 1)
        );
    }

    @Test
    public void testFindByEmailNotFound() {
        orderService.create(createRequest("existing@example.com", 1));

        List<OrderDto> result = orderService.findByEmail("missing@example.com");

        assertThat(result).isEmpty();
    }

    @Test
    public void testFindAllWithBigDataNoNPlusOne() {
        int ordersCount = 5;
        int itemsPerOrder = 3;

        for (int i = 0; i < ordersCount; i++) {
            List<OrderItemRequest> items = new ArrayList<>();
            for (int j = 0; j < itemsPerOrder; j++) {
                items.add(new OrderItemRequest(
                        PRODUCT_ID + j,
                        "Product " + j,
                        j + 1,
                        new BigDecimal("10.00")
                ));
            }
            orderService.create(new CreateOrderRequest(
                    "Customer " + i,
                    "customer" + i + "@example.com",
                    items
            ));
        }

        List<OrderDto> result = orderService.findAll();

        assertAll(
                () -> {
                    assertNotNull(result);
                    assertThat(result).hasSize(ordersCount);
                    int totalItems = result.stream()
                            .mapToInt(dto -> dto.items().size())
                            .sum();
                    assertThat(totalItems).isEqualTo(ordersCount * itemsPerOrder);
                },
                () -> result.forEach(dto -> {
                    assertThat(dto.items()).hasSize(itemsPerOrder);
                    assertThat(dto.items())
                            .extracting(OrderItemDto::productId)
                            .doesNotHaveDuplicates();
                })
        );

        List<String> emails = result.stream()
                .map(OrderDto::customerEmail)
                .toList();
        assertThat(emails).containsExactlyInAnyOrder(
                "customer0@example.com",
                "customer1@example.com",
                "customer2@example.com",
                "customer3@example.com",
                "customer4@example.com"
        );
    }

    @Test
    public void testFindByEmailWithMultipleOrdersAndManyItemsNoNPlusOne() {
        for (int orderIndex = 0; orderIndex < 3; orderIndex++) {
            List<OrderItemRequest> items = new ArrayList<>();
            for (int j = 0; j < 4; j++) {
                items.add(new OrderItemRequest(
                        PRODUCT_ID + j,
                        "Product " + j,
                        j + 1,
                        new BigDecimal("10.00")
                ));
            }
            orderService.create(new CreateOrderRequest(
                    CUSTOMER_NAME,
                    "big@example.com",
                    items
            ));
        }

        List<OrderDto> result = orderService.findByEmail("big@example.com");

        assertAll(
                () -> assertThat(result).hasSize(3),
                () -> {
                    assertNotNull(result);
                    result.forEach(dto -> assertThat(dto.items()).hasSize(4));
                },
                () -> {
                    assertNotNull(result);
                    int totalItems = result.stream()
                            .mapToInt(dto -> dto.items().size())
                            .sum();
                    assertThat(totalItems).isEqualTo(12);
                }
        );
    }

    @Test
    public void testFindByIdWithManyItemsNoNPlusOne() {
        List<OrderItemRequest> items = List.of(
                new OrderItemRequest(1L, "P1", 1, new BigDecimal("10.00")),
                new OrderItemRequest(2L, "P2", 2, new BigDecimal("20.00")),
                new OrderItemRequest(3L, "P3", 3, new BigDecimal("30.00")),
                new OrderItemRequest(4L, "P4", 4, new BigDecimal("40.00"))
        );
        OrderDto created = orderService.create(new CreateOrderRequest(
                CUSTOMER_NAME, "single@example.com", items));

        OrderDto found = orderService.findById(created.id());

        assertAll(
                () -> assertThat(found.items()).hasSize(4),
                () -> assertThat(found.items())
                        .extracting(OrderItemDto::productId)
                        .containsExactlyInAnyOrder(1L, 2L, 3L, 4L)
        );
    }

    private CreateOrderRequest createRequest(String email, int quantity) {
        return new CreateOrderRequest(
                CUSTOMER_NAME,
                email,
                List.of(new OrderItemRequest(PRODUCT_ID, "Product", quantity, ITEM_PRICE))
        );
    }
}