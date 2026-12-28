package ru.yandex.practicum.product.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.product.dto.CreateProductRequest;
import ru.yandex.practicum.product.dto.ProductDto;
import ru.yandex.practicum.product.dto.UpdateProductRequest;
import ru.yandex.practicum.product.service.ProductService;

import java.util.List;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping(path = "/api/products")
public class ProductController {
    private final ProductService productService;

    @GetMapping
    public List<ProductDto> findAll() {
        log.info("Получен запрос на поиск всех товаров");

        return productService.findAll();
    }

    @GetMapping("/{id}")
    public ProductDto findById(@PathVariable Long id) {
        log.info("Получен запрос на поиск товара по id");
        log.debug("id = {}", id);

        return productService.findById(id);
    }

    @GetMapping("/search")
    public List<ProductDto> findBySearch(@RequestParam String query) {
        log.info("Получен запрос на поиск всех товаров по названию");
        log.debug("query = {}", query);

        return productService.findBySearch(query);
    }

    @GetMapping("/category/{categoryId}")
    public List<ProductDto> findByCategory(@PathVariable Long categoryId) {
        log.info("Получен запрос на поиск всех товаров по категории");
        log.debug("categoryId = {}", categoryId);

        return productService.findByCategory(categoryId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductDto create(@Valid @RequestBody CreateProductRequest createProductRequest) {
        log.info("Получен запрос на создание товара");
        log.debug("createProductRequest = {}", createProductRequest);

        return productService.create(createProductRequest);
    }

    @PatchMapping("/{id}")
    public ProductDto update(@PathVariable Long id,
                             @Valid @RequestBody UpdateProductRequest updateProductRequest) {
        log.info("Получен запрос на обновление товара");
        log.debug("id = {}, updateProductRequest = {}", id, updateProductRequest);

        return productService.update(id, updateProductRequest);
    }
}
