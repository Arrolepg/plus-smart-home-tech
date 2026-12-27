package ru.yandex.practicum.inventory.exception;

public class InventoryQuantityException extends RuntimeException {
    public InventoryQuantityException(String message) {
        super(message);
    }
}
