package ru.yandex.practicum.product.mapper;

import lombok.experimental.UtilityClass;
import ru.yandex.practicum.product.dto.CategoryDto;
import ru.yandex.practicum.product.dto.CreateCategoryRequest;
import ru.yandex.practicum.product.entity.Category;

import java.util.List;

@UtilityClass
public class CategoryMapper {
    public Category toCategory(CreateCategoryRequest createCategoryRequest) {
        return Category.builder()
                .name(createCategoryRequest.name())
                .description(createCategoryRequest.description())
                .build();
    }

    public CategoryDto toCategoryDto(Category category) {
        if (category == null) {
            return null;
        }

        return CategoryDto.builder()
                .id(category.getId())
                .name(category.getName())
                .description(category.getDescription())
                .build();
    }

    public List<CategoryDto> toListCategoryDto(List<Category> categories) {
        return categories.stream()
                .map(CategoryMapper::toCategoryDto)
                .toList();
    }
}
