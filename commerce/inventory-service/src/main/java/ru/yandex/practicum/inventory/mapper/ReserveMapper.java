package ru.yandex.practicum.inventory.mapper;

import lombok.experimental.UtilityClass;
import ru.yandex.practicum.inventory.dto.ReserveResponse;

@UtilityClass
public class ReserveMapper {
    public ReserveResponse toReserveResponse(boolean success, Integer availableQuantity) {
        return ReserveResponse.builder()
                .success(success)
                .availableQuantity(availableQuantity)
                .message("Товар успешно зарезервирован")
                .build();
    }
}
