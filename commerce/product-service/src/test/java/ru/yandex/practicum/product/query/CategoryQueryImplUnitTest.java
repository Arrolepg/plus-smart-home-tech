package ru.yandex.practicum.product.query;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.product.entity.Category;
import ru.yandex.practicum.product.exception.NotFoundException;
import ru.yandex.practicum.product.repository.CategoryRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CategoryQueryImplUnitTest {
    private static final Long ID = 1L;
    private static final String NAME = "Name";

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryQueryImpl categoryQuery;

    @Test
    public void testFindCategoryWithCorrectParams() {
        Category category = createCategory();
        when(categoryRepository.findById(ID)).thenReturn(Optional.of(category));

        Category result = categoryQuery.findCategory(ID);

        assertAll(
                () -> assertThat(result).isEqualTo(category),
                () -> assertThat(result.getId()).isEqualTo(ID),
                () -> assertThat(result.getName()).isEqualTo(NAME)
        );

        verify(categoryRepository, times(1)).findById(ID);
        verifyNoMoreInteractions(categoryRepository);
    }

    @Test
    public void testFindCategoryNotFound() {
        when(categoryRepository.findById(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryQuery.findCategory(ID))
                .isInstanceOf(NotFoundException.class);

        verify(categoryRepository, times(1)).findById(ID);
        verifyNoMoreInteractions(categoryRepository);
    }

    private Category createCategory() {
        return Category.builder()
                .id(ID)
                .name(NAME)
                .build();
    }
}