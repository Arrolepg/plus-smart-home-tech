package ru.yandex.practicum.product.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record UpdateProductRequest(

        @Size(max = 255, message = "Название не может быть длиннее 255 символов")
        String name,

        @Size(max = 2000, message = "Описание не может быть длиннее 2000 символов")
        String description,

        @DecimalMin(value = "0.01", message = "Цена должна быть больше нуля")
        @Digits(integer = 10, fraction = 2, message = "Некорректный формат цены")
        BigDecimal price,

        Long categoryId,

        @Size(max = 2048, message = "Ссылка на изображение не может быть длиннее 2048 символов")
        String imageUrl,

        Boolean active
) {
        public UpdateProductRequest {
                name = name != null ? name.strip() : null;
                description = description != null ? description.strip() : null;
                imageUrl = imageUrl != null ? imageUrl.strip() : null;
        }
}