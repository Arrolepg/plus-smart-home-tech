package ru.yandex.practicum.product.service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.product.dto.CreateProductRequest;
import ru.yandex.practicum.product.dto.ProductDto;
import ru.yandex.practicum.product.dto.UpdateProductRequest;
import ru.yandex.practicum.product.entity.Category;
import ru.yandex.practicum.product.entity.Product;
import ru.yandex.practicum.product.exception.NotFoundException;
import ru.yandex.practicum.product.query.CategoryQueryImpl;
import ru.yandex.practicum.product.repository.CategoryRepository;
import ru.yandex.practicum.product.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@DataJpaTest(showSql = false)
@Import({ProductServiceImpl.class, CategoryQueryImpl.class})
public class ProductServiceIntegrationTest {
    private static final String NAME = "Name";
    private static final String NEW_NAME = "New Name";
    private static final String CATEGORY_NAME = "Category";
    private static final String DESCRIPTION = "Description";
    private static final BigDecimal PRICE = new BigDecimal("99.99");
    private static final String IMAGE_URL = "http://example.com/img.png";

    @Autowired
    private ProductService productService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    public void testCreateWithoutCategoryAndActiveTrueAsDefault() {
        ProductDto created = productService.create(
                new CreateProductRequest(NAME, DESCRIPTION, PRICE, null, IMAGE_URL));

        assertAll(
                () -> assertThat(created.id()).isNotNull(),
                () -> assertThat(created.name()).isEqualTo(NAME),
                () -> assertThat(created.category()).isNull(),
                () -> assertThat(created.active()).isTrue()
        );

        assertThat(productRepository.findById(created.id()))
                .isPresent()
                .get()
                .extracting(Product::getName)
                .isEqualTo(NAME);
    }

    @Test
    public void testCreateWithCategory() {
        Category category = categoryRepository.save(
                Category.builder().name(CATEGORY_NAME).description("d").build());

        ProductDto created = productService.create(
                new CreateProductRequest(NAME, DESCRIPTION, PRICE, category.getId(), IMAGE_URL));

        assertAll(
                () -> assertThat(created.id()).isNotNull(),
                () -> assertThat(created.category()).isNotNull(),
                () -> {
                    assertNotNull(created.category());
                    assertThat(created.category().id()).isEqualTo(category.getId());
                    assertThat(created.category().name()).isEqualTo(CATEGORY_NAME);
                }
        );
    }

    @Test
    public void testCreateWithNotFoundCategory() {
        assertThatThrownBy(() -> productService.create(
                new CreateProductRequest(NAME, DESCRIPTION, PRICE, 999L, IMAGE_URL)))
                .isInstanceOf(NotFoundException.class);

        assertThat(productRepository.count()).isZero();
    }

    @Test
    public void testFindByIdWithCorrectParam() {
        Category category = categoryRepository.save(
                Category.builder()
                        .name(CATEGORY_NAME)
                        .description("d")
                        .build()
        );
        ProductDto created = productService.create(
                new CreateProductRequest(NAME, DESCRIPTION, PRICE, category.getId(), IMAGE_URL));

        ProductDto found = productService.findById(created.id());

        assertAll(
                () -> assertThat(found.id()).isEqualTo(created.id()),
                () -> assertThat(found.name()).isEqualTo(NAME),
                () -> assertThat(found.category().id()).isEqualTo(category.getId())
        );
    }

    @Test
    public void testFindByIdNotFound() {
        assertThatThrownBy(() -> productService.findById(999L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    public void testFindAll() {
        productService.create(new CreateProductRequest(NAME, DESCRIPTION, PRICE, null, IMAGE_URL));
        productService.create(new CreateProductRequest(NEW_NAME, DESCRIPTION, PRICE, null, IMAGE_URL));

        List<ProductDto> result = productService.findAll();

        assertAll(
                () -> assertThat(result).hasSize(2),
                () -> assertThat(result).extracting(ProductDto::name)
                        .containsExactlyInAnyOrder(NAME, NEW_NAME)
        );
    }

    @Test
    public void testFindBySearchCaseInsensitive() {
        productService.create(new CreateProductRequest("Test Product", DESCRIPTION, PRICE, null, IMAGE_URL));
        productService.create(new CreateProductRequest("Other", DESCRIPTION, PRICE, null, IMAGE_URL));

        List<ProductDto> result = productService.findBySearch("TEST");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().name()).isEqualTo("Test Product");
    }

    @Test
    public void testFindByCategory() {
        Category cat1 = categoryRepository.save(Category.builder().name(CATEGORY_NAME).build());
        Category cat2 = categoryRepository.save(Category.builder().name("Cat2").build());

        productService.create(new CreateProductRequest("P1", DESCRIPTION, PRICE, cat1.getId(), IMAGE_URL));
        productService.create(new CreateProductRequest("P2", DESCRIPTION, PRICE, cat1.getId(), IMAGE_URL));
        productService.create(new CreateProductRequest("P3", DESCRIPTION, PRICE, cat2.getId(), IMAGE_URL));

        List<ProductDto> result = productService.findByCategory(cat1.getId());

        assertThat(result).hasSize(2);
        assertThat(result).extracting(ProductDto::name)
                .containsExactlyInAnyOrder("P1", "P2");
    }

    @Test
    public void testUpdateWithCorrectFields() {
        Category category = categoryRepository.save(Category.builder().name(CATEGORY_NAME).build());
        ProductDto created = productService.create(
                new CreateProductRequest(NAME, DESCRIPTION, PRICE, category.getId(), IMAGE_URL));

        productService.update(created.id(), new UpdateProductRequest(
                NEW_NAME, "New description", new BigDecimal("199.99"),
                category.getId(), "http://new.png", false));

        Product updated = productRepository.findById(created.id()).orElseThrow();
        assertAll(
                () -> assertThat(updated.getName()).isEqualTo(NEW_NAME),
                () -> assertThat(updated.getDescription()).isEqualTo("New description"),
                () -> assertThat(updated.getPrice()).isEqualTo(new BigDecimal("199.99")),
                () -> assertThat(updated.getImageUrl()).isEqualTo("http://new.png"),
                () -> assertThat(updated.getActive()).isFalse()
        );
    }

    @Test
    public void testUpdateNotFound() {
        assertThatThrownBy(() -> productService.update(999L,
                new UpdateProductRequest(NAME, null, null, null, null, null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    public void testUpdateWithNullParamsSaveExist() {
        Category category = categoryRepository.save(Category.builder().name(CATEGORY_NAME).build());
        ProductDto created = productService.create(
                new CreateProductRequest(NAME, DESCRIPTION, PRICE, category.getId(), IMAGE_URL));

        ProductDto updated = productService.update(created.id(),
                new UpdateProductRequest(null, null, null, null, null, null));

        assertAll(
                () -> assertThat(updated.name()).isEqualTo(created.name()),
                () -> assertThat(updated.description()).isEqualTo(created.description()),
                () -> assertThat(updated.price()).isEqualTo(created.price()),
                () -> assertThat(updated.category().id()).isEqualTo(category.getId()),
                () -> assertThat(updated.active()).isEqualTo(created.active()),
                () -> assertThat(updated.imageUrl()).isEqualTo(created.imageUrl())
        );
    }
}