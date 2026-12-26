package ru.yandex.practicum.product.query;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.product.entity.Category;
import ru.yandex.practicum.product.exception.NotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

@DataJpaTest(showSql = false)
@Import(CategoryQueryImpl.class)
public class CategoryQueryIntegrationTest {
    private static final String NAME = "Name";

    @Autowired
    private CategoryQuery categoryQuery;

    @Autowired
    private TestEntityManager testEntityManager;

    @Test
    public void testFindCategoryWithCorrectParams() {
        Category created = saveCategory();

        Category found = categoryQuery.findCategory(created.getId());

        assertAll(
                () -> assertThat(found.getId()).isEqualTo(created.getId()),
                () -> assertThat(found.getName()).isEqualTo(created.getName())
        );
    }

    @Test
    public void testFindCategoryNotFound() {
        assertThatThrownBy(() -> categoryQuery.findCategory(999L))
                .isInstanceOf(NotFoundException.class);
    }

    private Category saveCategory() {
        Category category = Category.builder()
                .name(NAME)
                .build();
        return testEntityManager.persistAndFlush(category);
    }
}