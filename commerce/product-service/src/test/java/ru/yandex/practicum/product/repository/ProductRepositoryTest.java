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
        Product product = saveProduct(NAME, category, false);

        Optional<Product> result = productRepository.findByIdWithFetch(product.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getName()).isEqualTo(NAME);
        assertThat(result.get().getCategory()).isNotNull();
        assertThat(result.get().getCategory().getId()).isEqualTo(category.getId());
    }

    @Test
    public void testFindByIdWithFetchWithoutCategory() {
        Product product = saveProduct(NAME, null, true);

        Optional<Product> result = productRepository.findByIdWithFetch(product.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getCategory()).isNull();
    }

    @Test
    public void testFindByIdWithFetchNotFound() {
        assertThat(productRepository.findByIdWithFetch(999L)).isEmpty();
    }

    @Test
    public void testFindAllByActiveTrueWithFetch() {
        Category category = saveCategory(CATEGORY_NAME);
        saveProduct(NAME, category, true);
        saveProduct(OTHER_NAME, null, true);

        List<Product> result = productRepository.findAllByActiveTrueWithFetch();

        assertThat(result).hasSize(2);
        assertThat(result).extracting(Product::getName)
                .containsExactlyInAnyOrder(NAME, OTHER_NAME);
    }

    @Test
    public void testFindAllByActiveTrueWithFetchOnlyActive() {
        Category category = saveCategory(CATEGORY_NAME);
        saveProduct(NAME, category, true);
        saveProduct(OTHER_NAME, null, false);

        List<Product> result = productRepository.findAllByActiveTrueWithFetch();

        assertThat(result).hasSize(1);
        assertThat(result).extracting(Product::getName)
                .containsExactlyInAnyOrder(NAME);
    }

    @Test
    public void testFindAllByQueryAndActiveTrueWithFetchCaseInsensitive() {
        Category category = saveCategory(CATEGORY_NAME);
        saveProduct(NAME, category, true);
        saveProduct(OTHER_NAME, null, true);

        List<Product> result = productRepository.findAllByQueryAndActiveTrueWithFetch("product");

        assertThat(result).hasSize(2);
    }

    @Test
    public void testFindAllByQueryAndActiveTrueWithFetchPartialMatch() {
        Category category = saveCategory(CATEGORY_NAME);
        saveProduct(NAME, category, true);
        saveProduct(OTHER_NAME, null, true);

        List<Product> result = productRepository.findAllByQueryAndActiveTrueWithFetch("other");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getName()).isEqualTo(OTHER_NAME);
    }

    @Test
    public void testFindAllByQueryAndActiveTrueWithFetchNoMatches() {
        saveProduct(NAME, null, true);

        List<Product> result = productRepository.findAllByQueryAndActiveTrueWithFetch("zzz");

        assertThat(result).isEmpty();
    }

    @Test
    public void testFindAllByQueryAndActiveTrueWithFetchOnlyActive() {
        Category category = saveCategory(CATEGORY_NAME);
        saveProduct(NAME, category, true);
        saveProduct(OTHER_NAME, null, false);

        List<Product> result = productRepository.findAllByQueryAndActiveTrueWithFetch("product");

        assertThat(result).hasSize(1);
    }

    @Test
    public void testFindAllByCategoryIdAndActiveTrueWithFetch() {
        Category cat1 = saveCategory("Cat1");
        Category cat2 = saveCategory("Cat2");
        saveProduct(NAME, cat1, true);
        saveProduct(OTHER_NAME, cat1, true);
        saveProduct("Third", cat2, true);

        List<Product> result = productRepository.findAllByCategoryIdAndActiveTrueWithFetch(cat1.getId());

        assertThat(result).hasSize(2);
        assertThat(result).extracting(Product::getName)
                .containsExactlyInAnyOrder(NAME, OTHER_NAME);
    }

    @Test
    public void testFindAllByCategoryIdAndActiveTrueWithFetchOnlyProductsWithCategory() {
        Category cat = saveCategory(CATEGORY_NAME);
        saveProduct(NAME, cat, true);
        saveProduct(OTHER_NAME, null, true);

        List<Product> result = productRepository.findAllByCategoryIdAndActiveTrueWithFetch(cat.getId());

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getName()).isEqualTo(NAME);
    }

    @Test
    public void testFindAllByCategoryIdAndActiveTrueWithFetchOnlyActive() {
        Category cat1 = saveCategory("Cat1");
        Category cat2 = saveCategory("Cat2");
        saveProduct(NAME, cat1, true);
        saveProduct(OTHER_NAME, cat1, false);
        saveProduct("Third", cat2, true);

        List<Product> result = productRepository.findAllByCategoryIdAndActiveTrueWithFetch(cat1.getId());

        assertThat(result).hasSize(1);
        assertThat(result).extracting(Product::getName)
                .containsExactlyInAnyOrder(NAME);
    }

    private Category saveCategory(String name) {
        Category category = Category.builder()
                .name(name)
                .build();
        return testEntityManager.persistAndFlush(category);
    }

    private Product saveProduct(String name, Category category, Boolean isActive) {
        Product product = Product.builder()
                .name(name)
                .description("desc")
                .price(PRICE)
                .category(category)
                .imageUrl("http://example.com/img.png")
                .active(isActive)
                .build();
        return testEntityManager.persistAndFlush(product);
    }
}