package ru.yandex.practicum.product.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.product.dto.CreateProductRequest;
import ru.yandex.practicum.product.dto.ProductDto;
import ru.yandex.practicum.product.dto.UpdateProductRequest;
import ru.yandex.practicum.product.entity.Category;
import ru.yandex.practicum.product.entity.Product;
import ru.yandex.practicum.product.exception.NotFoundException;
import ru.yandex.practicum.product.mapper.ProductMapper;
import ru.yandex.practicum.product.query.CategoryQuery;
import ru.yandex.practicum.product.repository.ProductRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {
    private final ProductRepository productRepository;
    private final CategoryQuery categoryQuery;

    @Override
    public List<ProductDto> findAll() {
        List<Product> products = productRepository.findAllByActiveTrueWithFetch();

        return ProductMapper.toListProductDto(products);
    }

    @Override
    public ProductDto findById(Long id) {
        Product product = findProduct(id);

        return ProductMapper.toProductDto(product);
    }

    @Override
    public List<ProductDto> findBySearch(String query) {
        List<Product> products = productRepository.findAllByQueryAndActiveTrueWithFetch(query.trim());

        return ProductMapper.toListProductDto(products);
    }

    @Override
    public List<ProductDto> findByCategory(Long categoryId) {
        List<Product> products = productRepository.findAllByCategoryIdAndActiveTrueWithFetch(categoryId);

        return ProductMapper.toListProductDto(products);
    }

    @Override
    @Transactional
    public ProductDto create(CreateProductRequest createProductRequest) {
        Category category = checkCategory(createProductRequest.categoryId());

        Product product = ProductMapper.toProduct(createProductRequest, category);

        return ProductMapper.toProductDto(productRepository.save(product));
    }

    @Override
    @Transactional
    public ProductDto update(Long id, UpdateProductRequest updateProductRequest) {
        Product product = findProduct(id);

        applyUpdate(product, updateProductRequest);

        return ProductMapper.toProductDto(productRepository.save(product));
    }

    private Category checkCategory(Long categoryId) {
        if (categoryId == null) {
            return null;
        } else {
            return categoryQuery.findCategory(categoryId);
        }
    }

    private void applyUpdate(Product product, UpdateProductRequest updateProductRequest) {
        String name = updateProductRequest.name();
        if (name != null && !Objects.equals(product.getName(), name)) {
            product.setName(updateProductRequest.name());
        }

        String description = updateProductRequest.description();
        if (updateProductRequest.description() != null && !Objects.equals(product.getDescription(), description)) {
            product.setDescription(description);
        }

        BigDecimal price = updateProductRequest.price();
        if (price != null && !Objects.equals(product.getPrice(), price)) {
            product.setPrice(price);
        }

        Long categoryId = updateProductRequest.categoryId();
        if (categoryId != null) {
            Long currentCategoryId = product.getCategory() != null ? product.getCategory().getId() : null;
            if (!Objects.equals(currentCategoryId, categoryId)) {
                product.setCategory(categoryQuery.findCategory(categoryId));
            }
        }

        String imageUrl = updateProductRequest.imageUrl();
        if (imageUrl != null && !Objects.equals(product.getImageUrl(), imageUrl)) {
            product.setImageUrl(imageUrl);
        }

        Boolean active = updateProductRequest.active();
        if (active != null && !Objects.equals(product.getActive(), active)) {
            product.setActive(active);
        }
    }

    private Product findProduct(Long id) {
        return productRepository.findByIdWithFetch(id)
                .orElseThrow(
                        () -> new NotFoundException("Товар с id = " + id + " не найден")
                );
    }
}
