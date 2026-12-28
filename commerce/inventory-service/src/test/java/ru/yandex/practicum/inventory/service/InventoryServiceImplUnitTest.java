package ru.yandex.practicum.inventory.service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class InventoryServiceImplUnitTest {
    private static final Long INVENTORY_ID = 1L;
    private static final Long PRODUCT_ID = 10L;
    private static final Integer QUANTITY = 100;
    private static final Integer RESERVED = 20;

    @Mock
    private InventoryRepository inventoryRepository;

    @InjectMocks
    private InventoryServiceImpl inventoryService;

    @Test
    public void testFindAll() {
        Inventory inventory = createInventory();
        when(inventoryRepository.findAll()).thenReturn(List.of(inventory));

        List<InventoryDto> result = inventoryService.findAll();

        assertAll(
                () -> assertThat(result).hasSize(1),
                () -> {
                    assertNotNull(result);
                    assertThat(result.getFirst().id()).isEqualTo(INVENTORY_ID);
                    assertThat(result.getFirst().productId()).isEqualTo(PRODUCT_ID);
                    assertThat(result.getFirst().quantity()).isEqualTo(QUANTITY);
                    assertThat(result.getFirst().reservedQuantity()).isEqualTo(RESERVED);
                    assertThat(result.getFirst().availableQuantity()).isEqualTo(QUANTITY - RESERVED);
                }
        );

        verify(inventoryRepository).findAll();
        verifyNoMoreInteractions(inventoryRepository);
    }

    @Test
    public void testFindAllEmpty() {
        when(inventoryRepository.findAll()).thenReturn(List.of());

        List<InventoryDto> result = inventoryService.findAll();

        assertThat(result).isEmpty();

        verify(inventoryRepository).findAll();
        verifyNoMoreInteractions(inventoryRepository);
    }

    @Test
    public void testFindByProductIdWithCorrectParam() {
        Inventory inventory = createInventory();
        when(inventoryRepository.findInventoryByProductId(PRODUCT_ID))
                .thenReturn(Optional.of(inventory));

        InventoryDto result = inventoryService.findByProductId(PRODUCT_ID);

        assertAll(
                () -> assertThat(result.id()).isEqualTo(INVENTORY_ID),
                () -> assertThat(result.productId()).isEqualTo(PRODUCT_ID),
                () -> assertThat(result.quantity()).isEqualTo(QUANTITY),
                () -> assertThat(result.reservedQuantity()).isEqualTo(RESERVED),
                () -> assertThat(result.availableQuantity()).isEqualTo(QUANTITY - RESERVED)
        );

        verify(inventoryRepository).findInventoryByProductId(PRODUCT_ID);
        verifyNoMoreInteractions(inventoryRepository);
    }

    @Test
    public void testFindByProductIdNotFound() {
        when(inventoryRepository.findInventoryByProductId(PRODUCT_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.findByProductId(PRODUCT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoMoreInteractions(inventoryRepository);
    }

    @Test
    public void testCreateWithCorrectFields() {
        when(inventoryRepository.existsInventoryByProductId(PRODUCT_ID)).thenReturn(false);
        when(inventoryRepository.save(any(Inventory.class))).thenAnswer(inv -> {
            Inventory inventory = inv.getArgument(0);
            inventory.setId(INVENTORY_ID);
            inventory.setReservedQuantity(0);
            return inventory;
        });

        InventoryDto result = inventoryService.create(
                new UpdateInventoryRequest(PRODUCT_ID, QUANTITY));

        assertAll(
                () -> assertThat(result.id()).isEqualTo(INVENTORY_ID),
                () -> assertThat(result.productId()).isEqualTo(PRODUCT_ID),
                () -> assertThat(result.quantity()).isEqualTo(QUANTITY),
                () -> assertThat(result.reservedQuantity()).isEqualTo(0),
                () -> assertThat(result.availableQuantity()).isEqualTo(QUANTITY)
        );

        ArgumentCaptor<Inventory> captor = ArgumentCaptor.forClass(Inventory.class);
        verify(inventoryRepository).save(captor.capture());
        assertThat(captor.getValue().getProductId()).isEqualTo(PRODUCT_ID);
        assertThat(captor.getValue().getQuantity()).isEqualTo(QUANTITY);
    }

    @Test
    public void testCreateWithAlreadyExists() {
        when(inventoryRepository.existsInventoryByProductId(PRODUCT_ID)).thenReturn(true);

        assertThatThrownBy(() -> inventoryService.create(
                new UpdateInventoryRequest(PRODUCT_ID, QUANTITY)))
                .isInstanceOf(AlreadyExistsException.class);

        verify(inventoryRepository, never()).save(any());
    }

    @Test
    public void testCreateReserveWithCorrectFields() {
        Inventory inventory = createInventory();
        when(inventoryRepository.findInventoryByProductId(PRODUCT_ID))
                .thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ReserveResponse response = inventoryService.createReserve(
                new ReserveRequest(PRODUCT_ID, 30));

        assertAll(
                () -> assertThat(response.success()).isTrue(),
                () -> assertThat(response.availableQuantity()).isEqualTo(50),
                () -> assertThat(inventory.getReservedQuantity()).isEqualTo(50)
        );

        verify(inventoryRepository).findInventoryByProductId(PRODUCT_ID);
        verify(inventoryRepository).save(inventory);
    }

    @Test
    public void testCreateReserveNotFound() {
        when(inventoryRepository.findInventoryByProductId(PRODUCT_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.createReserve(
                new ReserveRequest(PRODUCT_ID, 10)))
                .isInstanceOf(NotFoundException.class);

        verify(inventoryRepository, never()).save(any());
    }

    @Test
    public void testCreateReserveWithInsufficientStock() {
        Inventory inventory = createInventory();
        when(inventoryRepository.findInventoryByProductId(PRODUCT_ID))
                .thenReturn(Optional.of(inventory));

        assertThatThrownBy(() -> inventoryService.createReserve(
                new ReserveRequest(PRODUCT_ID, 100)))
                .isInstanceOf(InsufficientStockException.class);

        verify(inventoryRepository, never()).save(any());
    }

    @Test
    public void testCreateReserveExactlyAvailable() {
        Inventory inventory = createInventory();
        when(inventoryRepository.findInventoryByProductId(PRODUCT_ID))
                .thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        ReserveResponse response = inventoryService.createReserve(
                new ReserveRequest(PRODUCT_ID, QUANTITY - RESERVED));

        assertThat(response.success()).isTrue();
        assertThat(response.availableQuantity()).isEqualTo(0);
        assertThat(inventory.getReservedQuantity()).isEqualTo(QUANTITY);
    }

    @Test
    public void testUpdateWithCorrectFields() {
        Inventory inventory = createInventory();
        when(inventoryRepository.findInventoryByProductId(PRODUCT_ID))
                .thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        InventoryDto result = inventoryService.update(
                new UpdateInventoryRequest(PRODUCT_ID, 200));

        assertAll(
                () -> assertThat(inventory.getQuantity()).isEqualTo(200),
                () -> assertThat(result.quantity()).isEqualTo(200),
                () -> assertThat(result.availableQuantity()).isEqualTo(200 - RESERVED)
        );

        verify(inventoryRepository).findInventoryByProductId(PRODUCT_ID);
        verify(inventoryRepository).save(inventory);
    }

    @Test
    public void testUpdateWithQuantityLessThanReserved() {
        Inventory inventory = createInventory();
        when(inventoryRepository.findInventoryByProductId(PRODUCT_ID))
                .thenReturn(Optional.of(inventory));

        assertThatThrownBy(() -> inventoryService.update(
                new UpdateInventoryRequest(PRODUCT_ID, RESERVED - 1)))
                .isInstanceOf(InventoryQuantityException.class);

        verify(inventoryRepository, never()).save(any());
    }

    @Test
    public void testUpdateWithQuantityEqualToReserved() {
        Inventory inventory = createInventory();
        when(inventoryRepository.findInventoryByProductId(PRODUCT_ID))
                .thenReturn(Optional.of(inventory));
        when(inventoryRepository.save(any(Inventory.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        InventoryDto result = inventoryService.update(
                new UpdateInventoryRequest(PRODUCT_ID, RESERVED));

        assertAll(
                () -> assertThat(inventory.getQuantity()).isEqualTo(RESERVED),
                () -> assertThat(result.availableQuantity()).isEqualTo(0)
        );

        verify(inventoryRepository).save(inventory);
    }

    @Test
    public void testUpdateNotFound() {
        when(inventoryRepository.findInventoryByProductId(PRODUCT_ID))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.update(
                new UpdateInventoryRequest(PRODUCT_ID, 200)))
                .isInstanceOf(NotFoundException.class);

        verify(inventoryRepository, never()).save(any());
    }

    private Inventory createInventory() {
        return Inventory.builder()
                .id(INVENTORY_ID)
                .productId(PRODUCT_ID)
                .quantity(QUANTITY)
                .reservedQuantity(RESERVED)
                .build();
    }
}