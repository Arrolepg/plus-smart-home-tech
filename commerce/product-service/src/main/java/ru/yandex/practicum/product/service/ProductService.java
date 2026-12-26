package ru.yandex.practicum.product.service;

import ru.yandex.practicum.product.dto.CreateProductRequest;
import ru.yandex.practicum.product.dto.ProductDto;
import ru.yandex.practicum.product.dto.UpdateProductRequest;

import java.util.List;

public interface ProductService {
    List<ProductDto> findAll();

    ProductDto findById(Long id);

    List<ProductDto> findBySearch(String query);

    List<ProductDto> findByCategory(Long categoryId);

    ProductDto create(CreateProductRequest createProductRequest);

    ProductDto update(Long id, UpdateProductRequest updateProductRequest);
}
