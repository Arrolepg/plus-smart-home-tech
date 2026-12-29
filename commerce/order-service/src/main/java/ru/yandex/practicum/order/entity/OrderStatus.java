package ru.yandex.practicum.order.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum OrderStatus {
    CREATED("Заказ создан"),
    CONFIRMED("Заказ подтвержден"),
    REJECTED("Заказ отклонен"),
    CANCELED("Заказ отменен пользователем");

    private final String details;
}
