package ru.yandex.practicum.product.mapper;

import lombok.experimental.UtilityClass;
import ru.yandex.practicum.product.dto.CreateProductRequest;
import ru.yandex.practicum.product.dto.ProductDto;
import ru.yandex.practicum.product.entity.Category;
import ru.yandex.practicum.product.entity.Product;

import java.util.List;

@UtilityClass
public class ProductMapper {
    public Product toProduct(CreateProductRequest createProductRequest, Category category) {
        return Product.builder()
                .name(createProductRequest.name())
                .description(createProductRequest.description())
                .price(createProductRequest.price())
                .category(category)
                .imageUrl(createProductRequest.imageUrl())
                .build();
    }

    public ProductDto toProductDto(Product product) {
        return ProductDto.builder()
                .id(product.getId())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .category(CategoryMapper.toCategoryDto(product.getCategory()))
                .imageUrl(product.getImageUrl())
                .active(product.getActive())
                .build();
    }

    public List<ProductDto> toListProductDto(List<Product> products) {
        return products.stream()
                .map(ProductMapper::toProductDto)
                .toList();
    }
}
