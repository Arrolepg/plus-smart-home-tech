package ru.yandex.practicum.order.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import ru.yandex.practicum.order.entity.Order;
import ru.yandex.practicum.order.entity.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
public class OrderRepositoryTest {
    private static final String CUSTOMER_NAME = "Customer";
    private static final String EMAIL = "customer@example.com";
    private static final String OTHER_EMAIL = "other@example.com";
    private static final BigDecimal PRICE = new BigDecimal("100.00");

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private TestEntityManager testEntityManager;

    @Test
    public void testFindAllByCustomerEmailFound() {
        Order saved = saveOrder(EMAIL);

        List<Order> result = orderRepository.findAllByCustomerEmail(EMAIL);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getId()).isEqualTo(saved.getId());
        assertThat(result.getFirst().getCustomerEmail()).isEqualTo(EMAIL);
    }

    @Test
    public void testFindAllByCustomerEmailNotFound() {
        saveOrder(EMAIL);

        List<Order> result = orderRepository.findAllByCustomerEmail("missing@example.com");

        assertThat(result).isEmpty();
    }

    @Test
    public void testFindAllByCustomerEmailDoesNotReturnOtherEmails() {
        saveOrder(EMAIL);
        saveOrder(OTHER_EMAIL);

        List<Order> result = orderRepository.findAllByCustomerEmail(EMAIL);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getCustomerEmail()).isEqualTo(EMAIL);
    }

    @Test
    public void testFindAllByCustomerEmailEmptyDb() {
        assertThat(orderRepository.findAllByCustomerEmail(EMAIL)).isEmpty();
    }

    @Test
    public void testFindAllByCustomerEmailReturnsMultipleOrders() {
        Order first = saveOrder(EMAIL);
        Order second = saveOrder(EMAIL);

        List<Order> result = orderRepository.findAllByCustomerEmail(EMAIL);

        assertThat(result).hasSize(2);
        assertThat(result).extracting(Order::getId)
                .containsExactlyInAnyOrder(first.getId(), second.getId());
    }

    @Test
    public void testFindAllByCustomerEmailMultipleOrdersMixedWithOtherEmails() {
        saveOrder(EMAIL);
        saveOrder(EMAIL);
        saveOrder(OTHER_EMAIL);

        List<Order> result = orderRepository.findAllByCustomerEmail(EMAIL);

        assertThat(result).hasSize(2);
        assertThat(result).allMatch(o -> o.getCustomerEmail().equals(EMAIL));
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
}