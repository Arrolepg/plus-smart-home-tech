package ru.yandex.practicum.product.query;

import ru.yandex.practicum.product.entity.Category;

public interface CategoryQuery {
    Category findCategory(Long id);
}
