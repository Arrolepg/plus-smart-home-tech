package ru.yandex.practicum.inventory.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.inventory.dto.InventoryDto;
import ru.yandex.practicum.inventory.dto.ReserveRequest;
import ru.yandex.practicum.inventory.dto.ReserveResponse;
import ru.yandex.practicum.inventory.dto.UpdateInventoryRequest;
import ru.yandex.practicum.inventory.entity.Inventory;
import ru.yandex.practicum.inventory.exception.AlreadyExistsException;
import ru.yandex.practicum.inventory.exception.InsufficientStockException;
import ru.yandex.practicum.inventory.exception.InventoryQuantityException;
import ru.yandex.practicum.inventory.exception.NotFoundException;
import ru.yandex.practicum.inventory.repository.InventoryRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

@DataJpaTest(showSql = false)
@Import(InventoryServiceImpl.class)
public class InventoryServiceIntegrationTest {
    private static final Long PRODUCT_ID = 10L;
    private static final Long OTHER_PRODUCT_ID = 20L;
    private static final Integer QUANTITY = 100;
    private static final Integer RESERVED = 20;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private InventoryRepository inventoryRepository;

    @Test
    public void testCreateWithCorrectFields() {
        InventoryDto created = inventoryService.create(
                new UpdateInventoryRequest(PRODUCT_ID, QUANTITY));

        assertAll(
                () -> assertThat(created.id()).isNotNull(),
                () -> assertThat(created.productId()).isEqualTo(PRODUCT_ID),
                () -> assertThat(created.quantity()).isEqualTo(QUANTITY),
                () -> assertThat(created.reservedQuantity()).isEqualTo(0),
                () -> assertThat(created.availableQuantity()).isEqualTo(QUANTITY)
        );

        assertThat(inventoryRepository.findInventoryByProductId(PRODUCT_ID))
                .isPresent()
                .get()
                .extracting(Inventory::getQuantity)
                .isEqualTo(QUANTITY);
    }

    @Test
    public void testCreateWithAlreadyExists() {
        inventoryService.create(new UpdateInventoryRequest(PRODUCT_ID, QUANTITY));

        assertThatThrownBy(() -> inventoryService.create(
                new UpdateInventoryRequest(PRODUCT_ID, 50)))
                .isInstanceOf(AlreadyExistsException.class);

        assertThat(inventoryRepository.count()).isEqualTo(1);
    }

    @Test
    public void testFindByProductIdWithCorrectParam() {
        inventoryService.create(new UpdateInventoryRequest(PRODUCT_ID, QUANTITY));

        InventoryDto found = inventoryService.findByProductId(PRODUCT_ID);

        assertAll(
                () -> assertThat(found.productId()).isEqualTo(PRODUCT_ID),
                () -> assertThat(found.quantity()).isEqualTo(QUANTITY)
        );
    }

    @Test
    public void testFindByProductIdNotFound() {
        assertThatThrownBy(() -> inventoryService.findByProductId(999L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    public void testFindAll() {
        inventoryService.create(new UpdateInventoryRequest(PRODUCT_ID, QUANTITY));
        inventoryService.create(new UpdateInventoryRequest(OTHER_PRODUCT_ID, 50));

        List<InventoryDto> result = inventoryService.findAll();

        assertAll(
                () -> assertThat(result).hasSize(2),
                () -> assertThat(result).extracting(InventoryDto::productId)
                        .containsExactlyInAnyOrder(PRODUCT_ID, OTHER_PRODUCT_ID)
        );
    }

    @Test
    public void testFindAllEmpty() {
        List<InventoryDto> result = inventoryService.findAll();

        assertThat(result).isEmpty();
        assertThat(inventoryRepository.count()).isZero();
    }

    @Test
    public void testFindAllCalculatesAvailableQuantity() {
        inventoryService.create(new UpdateInventoryRequest(PRODUCT_ID, QUANTITY));
        inventoryService.createReserve(new ReserveRequest(PRODUCT_ID, 30));

        List<InventoryDto> result = inventoryService.findAll();

        InventoryDto dto = result.stream()
                .filter(i -> i.productId().equals(PRODUCT_ID))
                .findFirst()
                .orElseThrow();
        assertAll(
                () -> assertThat(dto.quantity()).isEqualTo(QUANTITY),
                () -> assertThat(dto.reservedQuantity()).isEqualTo(30),
                () -> assertThat(dto.availableQuantity()).isEqualTo(QUANTITY - 30)
        );
    }

    @Test
    public void testCreateReserveWithCorrectFields() {
        inventoryService.create(new UpdateInventoryRequest(PRODUCT_ID, QUANTITY));

        ReserveResponse response = inventoryService.createReserve(
                new ReserveRequest(PRODUCT_ID, 30));

        assertAll(
                () -> assertThat(response.success()).isTrue(),
                () -> assertThat(response.availableQuantity()).isEqualTo(QUANTITY - 30)
        );

        Inventory saved = inventoryRepository.findInventoryByProductId(PRODUCT_ID).orElseThrow();
        assertThat(saved.getReservedQuantity()).isEqualTo(30);
    }

    @Test
    public void testCreateReserveMultipleTimes() {
        inventoryService.create(new UpdateInventoryRequest(PRODUCT_ID, QUANTITY));
        inventoryService.createReserve(new ReserveRequest(PRODUCT_ID, 20));
        inventoryService.createReserve(new ReserveRequest(PRODUCT_ID, 30));

        Inventory saved = inventoryRepository.findInventoryByProductId(PRODUCT_ID).orElseThrow();
        assertThat(saved.getReservedQuantity()).isEqualTo(50);
    }

    @Test
    public void testCreateReserveWithInsufficientStock() {
        inventoryService.create(new UpdateInventoryRequest(PRODUCT_ID, QUANTITY));

        assertThatThrownBy(() -> inventoryService.createReserve(
                new ReserveRequest(PRODUCT_ID, QUANTITY + 1)))
                .isInstanceOf(InsufficientStockException.class);

        Inventory saved = inventoryRepository.findInventoryByProductId(PRODUCT_ID).orElseThrow();
        assertThat(saved.getReservedQuantity()).isEqualTo(0);
    }

    @Test
    public void testCreateReserveNotFound() {
        assertThatThrownBy(() -> inventoryService.createReserve(
                new ReserveRequest(999L, 10)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    public void testUpdateWithCorrectFields() {
        inventoryService.create(new UpdateInventoryRequest(PRODUCT_ID, QUANTITY));

        InventoryDto updated = inventoryService.update(
                new UpdateInventoryRequest(PRODUCT_ID, 200));

        assertAll(
                () -> assertThat(updated.quantity()).isEqualTo(200),
                () -> assertThat(updated.availableQuantity()).isEqualTo(200)
        );
    }

    @Test
    public void testUpdateWithQuantityLessThanReserved() {
        inventoryService.create(new UpdateInventoryRequest(PRODUCT_ID, QUANTITY));
        inventoryService.createReserve(new ReserveRequest(PRODUCT_ID, RESERVED));

        assertThatThrownBy(() -> inventoryService.update(
                new UpdateInventoryRequest(PRODUCT_ID, RESERVED - 1)))
                .isInstanceOf(InventoryQuantityException.class);

        Inventory saved = inventoryRepository.findInventoryByProductId(PRODUCT_ID).orElseThrow();
        assertThat(saved.getQuantity()).isEqualTo(QUANTITY);
    }

    @Test
    public void testUpdateNotFound() {
        assertThatThrownBy(() -> inventoryService.update(
                new UpdateInventoryRequest(999L, 100)))
                .isInstanceOf(NotFoundException.class);
    }
}