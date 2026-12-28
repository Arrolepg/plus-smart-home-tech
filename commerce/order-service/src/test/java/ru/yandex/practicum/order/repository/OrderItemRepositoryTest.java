package ru.yandex.practicum.order.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import ru.yandex.practicum.order.entity.Order;
import ru.yandex.practicum.order.entity.OrderItem;
import ru.yandex.practicum.order.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
public class OrderItemRepositoryTest {
    private static final String CUSTOMER_NAME = "Customer";
    private static final String EMAIL = "customer@example.com";
    private static final String OTHER_EMAIL = "other@example.com";
    private static final BigDecimal PRICE = new BigDecimal("50.00");
    private static final String PRODUCT_NAME = "Product 1";
    private static final String OTHER_PRODUCT_NAME = "Product 2";

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private TestEntityManager testEntityManager;

    @Test
    public void testFindAllByOrderIdFound() {
        Order order = saveOrder(EMAIL);
        saveItem(order, 1L, PRODUCT_NAME);
        saveItem(order, 2L, OTHER_PRODUCT_NAME);

        List<OrderItem> result = orderItemRepository.findAllByOrderId(order.getId());

        assertThat(result).hasSize(2);
        assertThat(result).extracting(OrderItem::getProductId)
                .containsExactlyInAnyOrder(1L, 2L);
    }

    @Test
    public void testFindAllByOrderIdNotFound() {
        Order order = saveOrder(EMAIL);

        assertThat(orderItemRepository.findAllByOrderId(order.getId() + 999)).isEmpty();
    }

    @Test
    public void testFindAllByOrderIdDoesNotConfuseOrders() {
        Order first = saveOrder(EMAIL);
        Order second = saveOrder(OTHER_EMAIL);
        saveItem(first, 1L, PRODUCT_NAME);
        saveItem(second, 2L, OTHER_PRODUCT_NAME);

        List<OrderItem> result = orderItemRepository.findAllByOrderId(first.getId());

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getProductId()).isEqualTo(1L);
    }

    @Test
    public void testFindAllByOrderIdInWithMultipleOrders() {
        Order first = saveOrder(EMAIL);
        Order second = saveOrder(OTHER_EMAIL);
        saveItem(first, 1L, PRODUCT_NAME);
        saveItem(first, 2L, OTHER_PRODUCT_NAME);
        saveItem(second, 3L, "Product 3");

        List<OrderItem> result = orderItemRepository.findAllByOrderIdIn(
                List.of(first.getId(), second.getId()));

        assertThat(result).hasSize(3);
        assertThat(result).extracting(OrderItem::getProductId)
                .containsExactlyInAnyOrder(1L, 2L, 3L);
    }

    @Test
    public void testFindAllByOrderIdInOnlyForListedOrders() {
        Order first = saveOrder(EMAIL);
        Order second = saveOrder(OTHER_EMAIL);
        saveItem(first, 1L, PRODUCT_NAME);
        saveItem(second, 2L, OTHER_PRODUCT_NAME);

        List<OrderItem> result = orderItemRepository.findAllByOrderIdIn(List.of(first.getId()));

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getProductId()).isEqualTo(1L);
    }

    @Test
    public void testFindAllByOrderIdInNoMatches() {
        Order order = saveOrder(EMAIL);
        saveItem(order, 1L, PRODUCT_NAME);

        List<OrderItem> result = orderItemRepository.findAllByOrderIdIn(List.of(999L));

        assertThat(result).isEmpty();
    }

    @Test
    public void testFindAllByOrderIdInEmptyList() {
        Order order = saveOrder(EMAIL);
        saveItem(order, 1L, PRODUCT_NAME);

        List<OrderItem> result = orderItemRepository.findAllByOrderIdIn(List.of());

        assertThat(result).isEmpty();
    }

    @Test
    public void testFindAllByOrderIdInWithMultipleOrdersSameEmail() {
        Order first = saveOrder(EMAIL);
        Order second = saveOrder(OTHER_EMAIL);
        saveItem(first, 1L, PRODUCT_NAME);
        saveItem(second, 2L, OTHER_PRODUCT_NAME);

        List<OrderItem> result = orderItemRepository.findAllByOrderIdIn(
                List.of(first.getId(), second.getId()));

        assertThat(result).hasSize(2);
        assertThat(result).extracting(OrderItem::getProductId)
                .containsExactlyInAnyOrder(1L, 2L);
    }

    private Order saveOrder(String email) {
        Order order = Order.builder()
                .customerName(CUSTOMER_NAME)
                .customerEmail(email)
                .status(OrderStatus.CREATED)
                .price(PRICE)
                .createdAt(LocalDateTime.now())
                .build();
        return testEntityManager.persistAndFlush(order);
    }

    private void saveItem(Order order, Long productId, String productName) {
        OrderItem item = OrderItem.builder()
                .order(order)
                .productId(productId)
                .productName(productName)
                .quantity(1)
                .price(PRICE)
                .build();
        testEntityManager.persistAndFlush(item);
    }
}