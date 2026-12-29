package ru.yandex.practicum.order.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.order.dto.CreateOrderRequest;
import ru.yandex.practicum.order.dto.OrderDto;
import ru.yandex.practicum.order.service.OrderService;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/orders")
@Validated
public class OrderController {
    private final OrderService orderService;

    @GetMapping
    public List<OrderDto> findAll() {
        log.info("Получен запрос на поиск всех заказов");

        return orderService.findAll();
    }

    @GetMapping("/{id}")
    public OrderDto findById(@PathVariable Long id) {
        log.info("Получен запрос на поиск заказа по id");
        log.debug("id = {}", id);

        return orderService.findById(id);
    }

    @GetMapping("/by-email")
    public List<OrderDto> findByEmail(@RequestParam @NotBlank @Email String email) {
        log.info("Получен запрос на поиск всех заказов по email");
        log.debug("email = {}", email);

        return orderService.findByEmail(email);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto create(@Valid @RequestBody CreateOrderRequest createOrderRequest) {
        log.info("Получен запрос на создание заказа");
        log.debug("createOrderRequest = {}", createOrderRequest);

        return orderService.create(createOrderRequest);
    }
}
