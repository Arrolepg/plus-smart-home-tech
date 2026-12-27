package ru.yandex.practicum.inventory.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.inventory.dto.InventoryDto;
import ru.yandex.practicum.inventory.dto.ReserveRequest;
import ru.yandex.practicum.inventory.dto.ReserveResponse;
import ru.yandex.practicum.inventory.dto.UpdateInventoryRequest;
import ru.yandex.practicum.inventory.service.InventoryService;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/inventory")
public class InventoryController {
    private final InventoryService inventoryService;

    @GetMapping
    public List<InventoryDto> findAll() {
        log.info("Получен запрос на поиск всех записей остатков товаров");

        return inventoryService.findAll();
    }

    @GetMapping("/{productId}")
    public InventoryDto findByProductId(@PathVariable Long productId) {
        log.info("Получен запрос на поиск записи остатка для товара");
        log.debug("productId = {}", productId);

        return inventoryService.findByProductId(productId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryDto create(@Valid @RequestBody UpdateInventoryRequest updateInventoryRequest) {
        log.info("Получен запрос на создание записи остатка для нового товара");
        log.debug("updateInventoryRequest = {}", updateInventoryRequest);

        return inventoryService.create(updateInventoryRequest);
    }

    @PostMapping("/reserve")
    public ReserveResponse createReserve(@Valid @RequestBody ReserveRequest reserveRequest) {
        log.info("Получен запрос на создание резервации товара");
        log.debug("reserveRequest = {}", reserveRequest);

        return inventoryService.createReserve(reserveRequest);
    }

    @PutMapping
    public InventoryDto update(@Valid @RequestBody UpdateInventoryRequest updateInventoryRequest) {
        log.info("Получен запрос на обновление остатков товара");
        log.debug("updateInventoryRequest = {}", updateInventoryRequest);

        return inventoryService.update(updateInventoryRequest);
    }
}
