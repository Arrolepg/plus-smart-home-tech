package ru.yandex.practicum.product.dto;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public class RequestDtoTest {
    private final static String NAME = "Name";
    private final static String DESCRIPTION = "Description";
    private final static String IMAGE_URL = "http://image.test";

    @Test
    public void testCreateCategoryRequestTrim() {
        CreateCategoryRequest request = new CreateCategoryRequest(
                "   " + NAME + "\n",
                "\u2003" + DESCRIPTION
        );

        assertAll(
                () -> assertThat(request.name()).isEqualTo(NAME),
                () -> assertThat(request.description()).isEqualTo(DESCRIPTION)
        );
    }

    @Test
    public void testCreateCategoryRequestHandleNullBeforeValidation() {
        CreateCategoryRequest request = new CreateCategoryRequest(
                null,
                null
        );

        assertAll(
                () -> assertThat(request.name()).isNull(),
                () -> assertThat(request.description()).isNull()
        );
    }

    @Test
    public void testCreateProductRequestTrim() {
        CreateProductRequest request = new CreateProductRequest(
                "   " + NAME + "\t",
                "\u2000" + DESCRIPTION,
                new BigDecimal("99.99"),
                null,
                IMAGE_URL + "\u2002"
        );

        assertAll(
                () -> assertThat(request.name()).isEqualTo(NAME),
                () -> assertThat(request.description()).isEqualTo(DESCRIPTION),
                () -> assertThat(request.imageUrl()).isEqualTo(IMAGE_URL)
        );
    }

    @Test
    public void testCreateProductRequestHandleNullBeforeValidation() {
        CreateProductRequest request = new CreateProductRequest(
                null,
                null,
                null,
                null,
                null
        );

        assertAll(
                () -> assertThat(request.name()).isNull(),
                () -> assertThat(request.description()).isNull(),
                () -> assertThat(request.price()).isNull(),
                () -> assertThat(request.categoryId()).isNull(),
                () -> assertThat(request.imageUrl()).isNull()
        );
    }

    @Test
    public void testUpdateProductRequestTrim() {
        UpdateProductRequest request = new UpdateProductRequest(
                "   " + NAME + "\r",
                "\u2009" + DESCRIPTION,
                new BigDecimal("99.99"),
                null,
                IMAGE_URL + "\u3000",
                null
        );

        assertAll(
                () -> assertThat(request.name()).isEqualTo(NAME),
                () -> assertThat(request.description()).isEqualTo(DESCRIPTION),
                () -> assertThat(request.imageUrl()).isEqualTo(IMAGE_URL)
        );
    }

    @Test
    public void testUpdateProductRequestHandleNullBeforeValidation() {
        UpdateProductRequest request = new UpdateProductRequest(
                null,
                null,
                null,
                null,
                null,
                null
        );

        assertAll(
                () -> assertThat(request.name()).isNull(),
                () -> assertThat(request.description()).isNull(),
                () -> assertThat(request.price()).isNull(),
                () -> assertThat(request.categoryId()).isNull(),
                () -> assertThat(request.imageUrl()).isNull(),
                () -> assertThat(request.active()).isNull()
        );
    }
}
