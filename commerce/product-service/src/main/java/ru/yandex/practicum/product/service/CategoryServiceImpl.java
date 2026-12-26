package ru.yandex.practicum.product.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.product.dto.CategoryDto;
import ru.yandex.practicum.product.dto.CreateCategoryRequest;
import ru.yandex.practicum.product.entity.Category;
import ru.yandex.practicum.product.exception.AlreadyExistsException;
import ru.yandex.practicum.product.mapper.CategoryMapper;
import ru.yandex.practicum.product.query.CategoryQuery;
import ru.yandex.practicum.product.repository.CategoryRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryServiceImpl implements CategoryService {
    private final CategoryRepository categoryRepository;
    private final CategoryQuery categoryQuery;

    @Override
    public List<CategoryDto> findAll() {
        List<Category> categories = categoryRepository.findAll();

        return CategoryMapper.toListCategoryDto(categories);
    }

    @Override
    public CategoryDto findById(Long id) {
        Category category = categoryQuery.findCategory(id);

        return CategoryMapper.toCategoryDto(category);
    }

    @Override
    @Transactional
    public CategoryDto create(CreateCategoryRequest createCategoryRequest) {
        checkForCreate(createCategoryRequest.name());

        Category category = CategoryMapper.toCategory(createCategoryRequest);

        return CategoryMapper.toCategoryDto(categoryRepository.save(category));
    }

    private void checkForCreate(String name) {
        if (categoryRepository.existsCategoryByName(name)) {
            throw new AlreadyExistsException("Категория с name = " + name + " уже существует");
        }
    }
}
