package ru.yandex.practicum.product.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import ru.yandex.practicum.product.entity.Category;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
public class CategoryRepositoryTest {
    private static final String NAME = "Name";
    private static final String OTHER_NAME = "Other name";

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private TestEntityManager testEntityManager;

    @Test
    public void testExistsCategoryByNameExist() {
        saveCategory();
        assertThat(categoryRepository.existsCategoryByName(NAME)).isTrue();
    }

    @Test
    public void testExistsCategoryByNameNoExist() {
        assertThat(categoryRepository.existsCategoryByName(NAME)).isFalse();
    }

    @Test
    public void testExistsCategoryByNameDifferentValue() {
        saveCategory();
        assertThat(categoryRepository.existsCategoryByName(OTHER_NAME)).isFalse();
    }

    private void saveCategory() {
        Category category = Category.builder()
                .name(NAME)
                .build();
        testEntityManager.persistAndFlush(category);
    }
}