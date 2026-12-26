package ru.yandex.practicum.product.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import ru.yandex.practicum.product.entity.Category;
import ru.yandex.practicum.product.entity.Product;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
public class ProductRepositoryTest {
    private static final String NAME = "Product Name";
    private static final String OTHER_NAME = "Other Product";
    private static final String CATEGORY_NAME = "Category Name";
    private static final BigDecimal PRICE = new BigDecimal("99.99");

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private TestEntityManager testEntityManager;

    @Test
    public void testFindByIdWithFetchFound() {
        Category category = saveCategory(CATEGORY_NAME);
        Product product = saveProduct(NAME, category);

        Optional<Product> result = productRepository.findByIdWithFetch(product.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo(NAME);
        assertThat(result.get().getCategory()).isNotNull();
        assertThat(result.get().getCategory().getId()).isEqualTo(category.getId());
    }

    @Test
    public void testFindByIdWithFetchWithoutCategory() {
        Product product = saveProduct(NAME, null);

        Optional<Product> result = productRepository.findByIdWithFetch(product.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getCategory()).isNull();
    }

    @Test
    public void testFindByIdWithFetchNotFound() {
        assertThat(productRepository.findByIdWithFetch(999L)).isEmpty();
    }

    @Test
    public void testFindAllWithFetch() {
        Category category = saveCategory(CATEGORY_NAME);
        saveProduct(NAME, category);
        saveProduct(OTHER_NAME, null);

        List<Product> result = productRepository.findAllWithFetch();

        assertThat(result).hasSize(2);
        assertThat(result).extracting(Product::getName)
                .containsExactlyInAnyOrder(NAME, OTHER_NAME);
    }

    @Test
    public void testFindAllByQueryWithFetchCaseInsensitive() {
        Category category = saveCategory(CATEGORY_NAME);
        saveProduct(NAME, category);
        saveProduct(OTHER_NAME, null);

        List<Product> result = productRepository.findAllByQueryWithFetch("product");

        assertThat(result).hasSize(2);
    }

    @Test
    public void testFindAllByQueryWithFetchPartialMatch() {
        Category category = saveCategory(CATEGORY_NAME);
        saveProduct(NAME, category);
        saveProduct(OTHER_NAME, null);

        List<Product> result = productRepository.findAllByQueryWithFetch("other");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getName()).isEqualTo(OTHER_NAME);
    }

    @Test
    public void testFindAllByQueryWithFetchNoMatches() {
        saveProduct(NAME, null);

        List<Product> result = productRepository.findAllByQueryWithFetch("zzz");

        assertThat(result).isEmpty();
    }

    @Test
    public void testFindAllByCategoryIdWithFetch() {
        Category cat1 = saveCategory("Cat1");
        Category cat2 = saveCategory("Cat2");
        saveProduct(NAME, cat1);
        saveProduct(OTHER_NAME, cat1);
        saveProduct("Third", cat2);

        List<Product> result = productRepository.findAllByCategoryIdWithFetch(cat1.getId());

        assertThat(result).hasSize(2);
        assertThat(result).extracting(Product::getName)
                .containsExactlyInAnyOrder(NAME, OTHER_NAME);
    }

    @Test
    public void testFindAllByCategoryIdWithFetchOnlyProductsWithCategory() {
        Category cat = saveCategory(CATEGORY_NAME);
        saveProduct(NAME, cat);
        saveProduct(OTHER_NAME, null);

        List<Product> result = productRepository.findAllByCategoryIdWithFetch(cat.getId());

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getName()).isEqualTo(NAME);
    }

    private Category saveCategory(String name) {
        Category category = Category.builder()
                .name(name)
                .build();
        return testEntityManager.persistAndFlush(category);
    }

    private Product saveProduct(String name, Category category) {
        Product product = Product.builder()
                .name(name)
                .description("desc")
                .price(PRICE)
                .category(category)
                .imageUrl("http://example.com/img.png")
                .active(true)
                .build();
        return testEntityManager.persistAndFlush(product);
    }
}