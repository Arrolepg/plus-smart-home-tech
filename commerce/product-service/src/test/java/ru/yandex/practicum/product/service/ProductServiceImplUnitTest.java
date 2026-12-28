package ru.yandex.practicum.product.service;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.product.dto.CreateProductRequest;
import ru.yandex.practicum.product.dto.ProductDto;
import ru.yandex.practicum.product.dto.UpdateProductRequest;
import ru.yandex.practicum.product.entity.Category;
import ru.yandex.practicum.product.entity.Product;
import ru.yandex.practicum.product.exception.NotFoundException;
import ru.yandex.practicum.product.query.CategoryQuery;
import ru.yandex.practicum.product.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ProductServiceImplUnitTest {
    private static final Long PRODUCT_ID = 1L;
    private static final Long CATEGORY_ID = 10L;
    private static final String NAME = "Name";
    private static final String NEW_NAME = "New name";
    private static final String DESCRIPTION = "Description";
    private static final BigDecimal PRICE = new BigDecimal("99.99");
    private static final String IMAGE_URL = "http://example.com/img.png";

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryQuery categoryQuery;

    @InjectMocks
    private ProductServiceImpl productService;

    @Test
    public void testFindAll() {
        Product product = createProduct(createCategory());
        when(productRepository.findAllByActiveTrueWithFetch()).thenReturn(List.of(product));

        List<ProductDto> result = productService.findAll();

        assertAll(
                () -> assertThat(result).hasSize(1),
                () -> {
                    assertNotNull(result);
                    assertThat(result.getFirst().id()).isEqualTo(PRODUCT_ID);
                    assertThat(result.getFirst().name()).isEqualTo(NAME);
                }
        );

        verify(productRepository).findAllByActiveTrueWithFetch();
        verifyNoInteractions(categoryQuery);
    }

    @Test
    public void testFindByIdWithCorrectParam() {
        Product product = createProduct(createCategory());
        when(productRepository.findByIdWithFetch(PRODUCT_ID)).thenReturn(Optional.of(product));

        ProductDto result = productService.findById(PRODUCT_ID);

        assertAll(
                () -> assertThat(result.id()).isEqualTo(PRODUCT_ID),
                () -> assertThat(result.name()).isEqualTo(NAME)
        );

        verify(productRepository).findByIdWithFetch(PRODUCT_ID);
        verifyNoInteractions(categoryQuery);
    }

    @Test
    public void testFindByIdNotFound() {
        when(productRepository.findByIdWithFetch(PRODUCT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(PRODUCT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(categoryQuery);
    }

    @Test
    public void testFindBySearchTrimsQuery() {
        Product product = createProduct(createCategory());
        when(productRepository.findAllByQueryAndActiveTrueWithFetch("nam")).thenReturn(List.of(product));

        List<ProductDto> result = productService.findBySearch("  nam  ");

        assertThat(result).hasSize(1);
        verify(productRepository).findAllByQueryAndActiveTrueWithFetch("nam");
        verifyNoInteractions(categoryQuery);
    }

    @Test
    public void testFindByCategory() {
        Product product = createProduct(createCategory());
        when(productRepository.findAllByCategoryIdAndActiveTrueWithFetch(CATEGORY_ID)).thenReturn(List.of(product));

        List<ProductDto> result = productService.findByCategory(CATEGORY_ID);

        assertThat(result).hasSize(1);
        verify(productRepository).findAllByCategoryIdAndActiveTrueWithFetch(CATEGORY_ID);
        verifyNoInteractions(categoryQuery);
    }

    @Test
    public void testCreateWithoutCategory() {
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(PRODUCT_ID);
            return p;
        });

        CreateProductRequest request = new CreateProductRequest(NAME, DESCRIPTION, PRICE, null, IMAGE_URL);
        ProductDto result = productService.create(request);

        assertAll(
                () -> assertThat(result.id()).isEqualTo(PRODUCT_ID),
                () -> assertThat(result.name()).isEqualTo(NAME),
                () -> assertThat(result.category()).isNull()
        );

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        assertThat(captor.getValue().getCategory()).isNull();
        verifyNoInteractions(categoryQuery);
    }

    @Test
    public void testCreateWithCategory() {
        Category category = createCategory();
        when(categoryQuery.findCategory(CATEGORY_ID)).thenReturn(category);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product product = inv.getArgument(0);
            product.setId(PRODUCT_ID);
            return product;
        });

        CreateProductRequest request = new CreateProductRequest(NAME, DESCRIPTION, PRICE, CATEGORY_ID, IMAGE_URL);
        ProductDto result = productService.create(request);

        assertAll(
                () -> assertThat(result.id()).isEqualTo(PRODUCT_ID),
                () -> assertThat(result.category()).isNotNull(),
                () -> {
                    assertNotNull(result.category());
                    assertThat(result.category().id()).isEqualTo(CATEGORY_ID);
                }
        );

        verify(categoryQuery).findCategory(CATEGORY_ID);
        verify(productRepository).save(any(Product.class));
    }

    @Test
    public void testCreateWithNotFoundCategory() {
        when(categoryQuery.findCategory(CATEGORY_ID)).thenThrow(new NotFoundException(""));

        CreateProductRequest request = new CreateProductRequest(NAME, DESCRIPTION, PRICE, CATEGORY_ID, IMAGE_URL);

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(NotFoundException.class);

        verify(productRepository, never()).save(any());
    }

    @Test
    public void testUpdateWithCorrectFields() {
        Category category = createCategory();
        Product product = createProduct(category);

        when(productRepository.findByIdWithFetch(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);

        UpdateProductRequest request = new UpdateProductRequest(
                NEW_NAME, "New description", new BigDecimal("199.99"), CATEGORY_ID, "http://new.png", false);
        ProductDto result = productService.update(PRODUCT_ID, request);

        assertAll(
                () -> assertThat(product.getName()).isEqualTo(NEW_NAME),
                () -> assertThat(product.getDescription()).isEqualTo("New description"),
                () -> assertThat(product.getPrice()).isEqualTo(new BigDecimal("199.99")),
                () -> assertThat(product.getImageUrl()).isEqualTo("http://new.png"),
                () -> assertThat(product.getActive()).isFalse(),
                () -> assertThat(result.name()).isEqualTo(NEW_NAME)
        );

        verify(categoryQuery, never()).findCategory(anyLong());
        verify(productRepository).save(product);
    }

    @Test
    public void testUpdateWithSameValues() {
        Category category = createCategory();
        Product product = createProduct(category);

        when(productRepository.findByIdWithFetch(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);

        UpdateProductRequest request = new UpdateProductRequest(
                NAME, DESCRIPTION, PRICE, CATEGORY_ID, IMAGE_URL, true);

        productService.update(PRODUCT_ID, request);

        assertAll(
                () -> assertThat(product.getName()).isEqualTo(NAME),
                () -> assertThat(product.getDescription()).isEqualTo(DESCRIPTION),
                () -> assertThat(product.getPrice()).isEqualTo(PRICE),
                () -> assertThat(product.getImageUrl()).isEqualTo(IMAGE_URL),
                () -> assertThat(product.getActive()).isTrue()
        );

        verify(categoryQuery, never()).findCategory(anyLong());
        verify(productRepository).save(product);
    }

    @Test
    public void testUpdateWithNullParamsSaveExist() {
        Product product = createProduct(createCategory());
        when(productRepository.findByIdWithFetch(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenReturn(product);

        UpdateProductRequest request = new UpdateProductRequest(
                null, null, null, null, null, null);

        ProductDto result = productService.update(PRODUCT_ID, request);

        assertAll(
                () -> assertThat(result.name()).isEqualTo(product.getName()),
                () -> assertThat(result.description()).isEqualTo(product.getDescription()),
                () -> assertThat(result.price()).isEqualTo(product.getPrice()),
                () -> assertThat(result.category().id()).isEqualTo(product.getCategory().getId()),
                () -> assertThat(result.active()).isEqualTo(product.getActive()),
                () -> assertThat(result.imageUrl()).isEqualTo(product.getImageUrl())
        );

        verify(productRepository).save(product);
        verifyNoInteractions(categoryQuery);
    }

    @Test
    public void testUpdateNotFound() {
        when(productRepository.findByIdWithFetch(PRODUCT_ID)).thenReturn(Optional.empty());

        UpdateProductRequest request = new UpdateProductRequest(
                NEW_NAME, null, null, null, null, null);

        assertThatThrownBy(() -> productService.update(PRODUCT_ID, request))
                .isInstanceOf(NotFoundException.class);

        verify(productRepository, never()).save(any());
        verifyNoInteractions(categoryQuery);
    }

    private Category createCategory() {
        return Category.builder()
                .id(CATEGORY_ID)
                .name("Category")
                .description(null)
                .build();
    }

    private Product createProduct(Category category) {
        return Product.builder()
                .id(PRODUCT_ID)
                .name(NAME)
                .description(DESCRIPTION)
                .price(PRICE)
                .category(category)
                .imageUrl(IMAGE_URL)
                .active(true)
                .build();
    }
}