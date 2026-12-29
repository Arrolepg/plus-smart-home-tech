package ru.yandex.practicum.product.query;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.product.entity.Category;
import ru.yandex.practicum.product.exception.NotFoundException;
import ru.yandex.practicum.product.repository.CategoryRepository;

@Component
@RequiredArgsConstructor
public class CategoryQueryImpl implements CategoryQuery {
    private final CategoryRepository categoryRepository;

    @Override
    public Category findCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(
                        () -> new NotFoundException("Категория с id = " + id + " не найдена")
                );
    }
}
