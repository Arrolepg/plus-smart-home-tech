package ru.yandex.practicum.inventory.mapper;

import lombok.experimental.UtilityClass;
import ru.yandex.practicum.inventory.dto.InventoryDto;
import ru.yandex.practicum.inventory.dto.UpdateInventoryRequest;
import ru.yandex.practicum.inventory.entity.Inventory;

import java.util.List;
import java.util.Map;

@UtilityClass
public class InventoryMapper {
    public Inventory toInventory(UpdateInventoryRequest updateInventoryRequest) {
        return Inventory.builder()
                .productId(updateInventoryRequest.productId())
                .quantity(updateInventoryRequest.quantity())
                .build();
    }

    public InventoryDto toInventoryDto(Inventory inventory, Integer availableQuantity) {
        return InventoryDto.builder()
                .id(inventory.getId())
                .productId(inventory.getProductId())
                .quantity(inventory.getQuantity())
                .reservedQuantity(inventory.getReservedQuantity())
                .availableQuantity(availableQuantity)
                .build();
    }

    public List<InventoryDto> toListInventoryDto(List<Inventory> inventories,
                                                 Map<Long, Integer> availableQuantitiesMap) {
        return inventories.stream()
                .map(inventory -> InventoryMapper.toInventoryDto(
                        inventory,
                        availableQuantitiesMap.get(inventory.getId())
                ))
                .toList();
    }
}
