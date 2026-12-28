package ru.yandex.practicum.product.service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.product.dto.CategoryDto;
import ru.yandex.practicum.product.dto.CreateCategoryRequest;
import ru.yandex.practicum.product.entity.Category;
import ru.yandex.practicum.product.exception.AlreadyExistsException;
import ru.yandex.practicum.product.exception.NotFoundException;
import ru.yandex.practicum.product.query.CategoryQuery;
import ru.yandex.practicum.product.repository.CategoryRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceImplUnitTest {
    private static final Long ID = 1L;
    private static final String NAME = "Name";
    private static final String DESCRIPTION = "Description";

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CategoryQuery categoryQuery;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    public void testFindAll() {
        Category category = createCategory();
        when(categoryRepository.findAll()).thenReturn(List.of(category));

        List<CategoryDto> result = categoryService.findAll();

        assertAll(
                () -> assertThat(result).hasSize(1),
                () -> {
                    assertNotNull(result);
                    assertThat(result.getFirst().id()).isEqualTo(ID);
                    assertThat(result.getFirst().name()).isEqualTo(NAME);
                }
        );

        verify(categoryRepository).findAll();
        verifyNoInteractions(categoryQuery);
    }

    @Test
    public void testFindByIdWithCorrectParam() {
        Category category = createCategory();
        when(categoryQuery.findCategory(ID)).thenReturn(category);

        CategoryDto result = categoryService.findById(ID);

        assertAll(
                () -> assertThat(result.id()).isEqualTo(ID),
                () -> assertThat(result.name()).isEqualTo(NAME)
        );

        verify(categoryQuery).findCategory(ID);
        verifyNoInteractions(categoryRepository);
    }

    @Test
    public void testFindByIdNotFound() {
        when(categoryQuery.findCategory(ID)).thenThrow(new NotFoundException(""));

        assertThatThrownBy(() -> categoryService.findById(ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(categoryRepository);
    }

    @Test
    public void testCreateWithCorrectFields() {
        when(categoryRepository.existsCategoryByName(NAME)).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> {
            Category c = inv.getArgument(0);
            c.setId(ID);
            return c;
        });

        CategoryDto result = categoryService.create(createRequest());

        assertAll(
                () -> assertThat(result.id()).isEqualTo(ID),
                () -> assertThat(result.name()).isEqualTo(NAME),
                () -> assertThat(result.description()).isEqualTo(DESCRIPTION)
        );

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo(NAME);
        assertThat(captor.getValue().getDescription()).isEqualTo(DESCRIPTION);
    }

    @Test
    public void testCreateWithExistName() {
        when(categoryRepository.existsCategoryByName(NAME)).thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(createRequest()))
                .isInstanceOf(AlreadyExistsException.class);

        verify(categoryRepository, never()).save(any());
    }

    private Category createCategory() {
        return Category.builder()
                .id(ID)
                .name(NAME)
                .description(DESCRIPTION)
                .build();
    }

    private CreateCategoryRequest createRequest() {
        return new CreateCategoryRequest(NAME, DESCRIPTION);
    }
}