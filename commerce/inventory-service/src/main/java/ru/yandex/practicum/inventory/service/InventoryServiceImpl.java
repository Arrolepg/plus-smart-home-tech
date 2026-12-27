package ru.yandex.practicum.inventory.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.inventory.dto.InventoryDto;
import ru.yandex.practicum.inventory.dto.ReserveRequest;
import ru.yandex.practicum.inventory.dto.ReserveResponse;
import ru.yandex.practicum.inventory.dto.UpdateInventoryRequest;
import ru.yandex.practicum.inventory.entity.Inventory;
import ru.yandex.practicum.inventory.exception.AlreadyExistsException;
import ru.yandex.practicum.inventory.exception.InsufficientStockException;
import ru.yandex.practicum.inventory.exception.InventoryQuantityException;
import ru.yandex.practicum.inventory.exception.NotFoundException;
import ru.yandex.practicum.inventory.mapper.InventoryMapper;
import ru.yandex.practicum.inventory.mapper.ReserveMapper;
import ru.yandex.practicum.inventory.repository.InventoryRepository;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InventoryServiceImpl implements InventoryService {
    private final InventoryRepository inventoryRepository;

    @Override
    public List<InventoryDto> findAll() {
        List<Inventory> inventories = inventoryRepository.findAll();
        if (inventories.isEmpty()) {
            return List.of();
        }

        Map<Long, Integer> availableQuantitiesMap = calculateAvailableQuantities(inventories);

        return InventoryMapper.toListInventoryDto(inventories, availableQuantitiesMap);
    }

    @Override
    public InventoryDto findByProductId(Long productId) {
        Inventory inventory = findInventory(productId);
        Integer availableQuantity = calculateAvailableQuantity(inventory.getQuantity(),
                inventory.getReservedQuantity());

        return InventoryMapper.toInventoryDto(inventory, availableQuantity);
    }

    @Override
    @Transactional
    public InventoryDto create(UpdateInventoryRequest updateInventoryRequest) {
        checkForExist(updateInventoryRequest.productId());

        Inventory inventory = InventoryMapper.toInventory(updateInventoryRequest);
        Inventory savedInventory = inventoryRepository.save(inventory);

        return InventoryMapper.toInventoryDto(savedInventory, savedInventory.getQuantity());
    }

    @Override
    @Transactional
    public ReserveResponse createReserve(ReserveRequest reserveRequest) {
        Inventory inventory = findInventory(reserveRequest.productId());
        Integer availableQuantity = calculateAvailableQuantity(inventory.getQuantity(),
                inventory.getReservedQuantity());

        checkQuantityToReserve(availableQuantity, reserveRequest.quantity());

        applyReserve(inventory, reserveRequest.quantity());
        Inventory updatedInventory = inventoryRepository.save(inventory);

        Integer updatedAvailableQuantity = calculateAvailableQuantity(updatedInventory.getQuantity(),
                updatedInventory.getReservedQuantity());

        return ReserveMapper.toReserveResponse(true, updatedAvailableQuantity);
    }

    @Override
    @Transactional
    public InventoryDto update(UpdateInventoryRequest updateInventoryRequest) {
        Inventory inventory = findInventory(updateInventoryRequest.productId());

        applyUpdate(inventory, updateInventoryRequest);
        Integer availableQuantity = calculateAvailableQuantity(inventory.getQuantity(),
                inventory.getReservedQuantity());

        return InventoryMapper.toInventoryDto(inventoryRepository.save(inventory), availableQuantity);
    }

    private void checkForExist(Long productId) {
        if (inventoryRepository.existsInventoryByProductId(productId)) {
            throw new AlreadyExistsException("Запись для товара с id = " + productId + " уже существует");
        }
    }

    private Inventory findInventory(Long productId) {
        return inventoryRepository.findInventoryByProductId(productId)
                .orElseThrow(
                        () -> new NotFoundException("Запись для товара с id = " + productId + " не найдена")
                );
    }

    private void applyUpdate(Inventory inventory, UpdateInventoryRequest updateInventoryRequest) {
        checkQuantity(updateInventoryRequest.quantity(), inventory.getReservedQuantity());

        inventory.setQuantity(updateInventoryRequest.quantity());
    }

    private void checkQuantity(Integer newQuantity, Integer reservedQuantity) {
        if (newQuantity < reservedQuantity) {
            throw new InventoryQuantityException("Новое количество товара = " + newQuantity +
                    " не может быть меньше текущего резерва = " + reservedQuantity);
        }
    }

    private Integer calculateAvailableQuantity(Integer quantity, Integer reservedQuantity) {
        return quantity - reservedQuantity;
    }

    private void checkQuantityToReserve(Integer availableQuantity, Integer quantityToReserve) {
        if (quantityToReserve > availableQuantity) {
            throw new InsufficientStockException("Товар в количестве " + quantityToReserve +
                    " не может быть зарезервирован, т к доступно " + availableQuantity);
        }
    }

    private void applyReserve(Inventory inventory, Integer quantityToReserve) {
        Integer currentReservedQuantity = inventory.getReservedQuantity();
        Integer newReservedQuantity = currentReservedQuantity + quantityToReserve;

        inventory.setReservedQuantity(newReservedQuantity);
    }

    private Map<Long, Integer> calculateAvailableQuantities(List<Inventory> inventories) {
        return inventories.stream()
                .collect(Collectors.toMap(
                        Inventory::getId,
                        inventory -> calculateAvailableQuantity(
                                inventory.getQuantity(),
                                inventory.getReservedQuantity()
                        )
                ));
    }
}
