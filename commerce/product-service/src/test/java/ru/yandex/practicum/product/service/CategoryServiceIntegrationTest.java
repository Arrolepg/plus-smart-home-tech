package ru.yandex.practicum.product.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.product.dto.CategoryDto;
import ru.yandex.practicum.product.dto.CreateCategoryRequest;
import ru.yandex.practicum.product.entity.Category;
import ru.yandex.practicum.product.exception.AlreadyExistsException;
import ru.yandex.practicum.product.exception.NotFoundException;
import ru.yandex.practicum.product.query.CategoryQueryImpl;
import ru.yandex.practicum.product.repository.CategoryRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

@DataJpaTest(showSql = false)
@Import({CategoryServiceImpl.class, CategoryQueryImpl.class})
public class CategoryServiceIntegrationTest {
    private static final String NAME = "Name";
    private static final String NEW_NAME = "New name";
    private static final String DESCRIPTION = "Description";

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    public void testCreateWithCorrectFields() {
        CategoryDto created = categoryService.create(createRequest(NAME));

        assertAll(
                () -> assertThat(created.id()).isNotNull(),
                () -> assertThat(created.name()).isEqualTo(NAME),
                () -> assertThat(created.description()).isEqualTo(DESCRIPTION)
        );

        assertThat(categoryRepository.findById(created.id()))
                .isPresent()
                .get()
                .extracting(Category::getName)
                .isEqualTo(NAME);
    }

    @Test
    public void testCreateWithExistName() {
        categoryService.create(createRequest(NAME));

        assertThatThrownBy(() -> categoryService.create(createRequest(NAME)))
                .isInstanceOf(AlreadyExistsException.class);

        assertThat(categoryRepository.count()).isEqualTo(1);
    }

    @Test
    public void testFindByIdWithCorrectParam() {
        CategoryDto created = categoryService.create(createRequest(NAME));

        CategoryDto found = categoryService.findById(created.id());

        assertAll(
                () -> assertThat(found.id()).isEqualTo(created.id()),
                () -> assertThat(found.name()).isEqualTo(created.name())
        );
    }

    @Test
    public void testFindByIdNotFound() {
        assertThatThrownBy(() -> categoryService.findById(999L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    public void testFindAll() {
        categoryService.create(createRequest(NAME));
        categoryService.create(createRequest(NEW_NAME));

        List<CategoryDto> result = categoryService.findAll();

        assertAll(
                () -> assertThat(result).hasSize(2),
                () -> assertThat(result).extracting(CategoryDto::name)
                        .containsExactlyInAnyOrder(NAME, NEW_NAME)
        );
    }

    private CreateCategoryRequest createRequest(String name) {
        return new CreateCategoryRequest(name, DESCRIPTION);
    }
}