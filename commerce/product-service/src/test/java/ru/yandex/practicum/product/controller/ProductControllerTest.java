package ru.yandex.practicum.product.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.product.dto.CategoryDto;
import ru.yandex.practicum.product.dto.CreateProductRequest;
import ru.yandex.practicum.product.dto.ProductDto;
import ru.yandex.practicum.product.dto.UpdateProductRequest;
import ru.yandex.practicum.product.exception.NotFoundException;
import ru.yandex.practicum.product.service.ProductService;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
public class ProductControllerTest {
    private static final String API_PREFIX = "/api/products";
    private static final Long PRODUCT_ID = 1L;
    private static final Long CATEGORY_ID = 10L;
    private static final String NAME = "Name";
    private static final String DESCRIPTION = "Description";
    private static final BigDecimal PRICE = new BigDecimal("99.99");
    private static final String IMAGE_URL = "http://example.com/img.png";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProductService productService;

    @Test
    public void testFindAll() throws Exception {
        when(productService.findAll()).thenReturn(List.of(createProductDto()));

        mockMvc.perform(get(API_PREFIX))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(PRODUCT_ID),
                        jsonPath("$[0].name").value(NAME)
                );

        verify(productService).findAll();
        verifyNoMoreInteractions(productService);
    }

    @Test
    public void testFindByIdWithCorrectParam() throws Exception {
        when(productService.findById(eq(PRODUCT_ID))).thenReturn(createProductDto());

        mockMvc.perform(get(API_PREFIX + "/" + PRODUCT_ID))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(PRODUCT_ID),
                        jsonPath("$.name").value(NAME),
                        jsonPath("$.category.id").value(CATEGORY_ID)
                );

        verify(productService).findById(eq(PRODUCT_ID));
        verifyNoMoreInteractions(productService);
    }

    @Test
    public void testFindByIdWithNotFound() throws Exception {
        when(productService.findById(eq(PRODUCT_ID))).thenThrow(new NotFoundException(""));

        mockMvc.perform(get(API_PREFIX + "/" + PRODUCT_ID))
                .andExpectAll(status().isNotFound());

        verify(productService).findById(eq(PRODUCT_ID));
        verifyNoMoreInteractions(productService);
    }

    @Test
    public void testFindByIdWithWrongParam() throws Exception {
        mockMvc.perform(get(API_PREFIX + "/aaaa"))
                .andExpectAll(status().isInternalServerError());

        verifyNoInteractions(productService);
    }

    @Test
    public void testFindBySearchWithCorrectParam() throws Exception {
        when(productService.findBySearch(eq("nam"))).thenReturn(List.of(createProductDto()));

        mockMvc.perform(get(API_PREFIX + "/search").param("query", "nam"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(PRODUCT_ID)
                );

        verify(productService).findBySearch(eq("nam"));
        verifyNoMoreInteractions(productService);
    }

    @Test
    public void testFindBySearchWithoutQueryParam() throws Exception {
        mockMvc.perform(get(API_PREFIX + "/search"))
                .andExpectAll(status().isInternalServerError());

        verifyNoInteractions(productService);
    }

    @Test
    public void testFindByCategoryWithCorrectParam() throws Exception {
        when(productService.findByCategory(eq(CATEGORY_ID))).thenReturn(List.of(createProductDto()));

        mockMvc.perform(get(API_PREFIX + "/category/" + CATEGORY_ID))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(PRODUCT_ID)
                );

        verify(productService).findByCategory(eq(CATEGORY_ID));
        verifyNoMoreInteractions(productService);
    }

    @Test
    public void testFindByCategoryWithWrongParam() throws Exception {
        mockMvc.perform(get(API_PREFIX + "/category/aaaa"))
                .andExpectAll(status().isInternalServerError());

        verifyNoInteractions(productService);
    }

    @Test
    public void testCreateWithCorrectFields() throws Exception {
        when(productService.create(any(CreateProductRequest.class))).thenReturn(createProductDto());

        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCreateRequest(NAME, PRICE))))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.id").value(PRODUCT_ID),
                        jsonPath("$.name").value(NAME)
                );

        verify(productService).create(any(CreateProductRequest.class));
        verifyNoMoreInteractions(productService);
    }

    @Test
    public void testCreateWithBlankName() throws Exception {
        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createCreateRequest("", PRICE))))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    public void testCreateWithLargeName() throws Exception {
        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createCreateRequest("a".repeat(256), PRICE))))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    public void testCreateWithNullPrice() throws Exception {
        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createCreateRequest(NAME, null))))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    public void testCreateWithPriceTooSmall() throws Exception {
        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createCreateRequest(NAME, new BigDecimal("0.00")))))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    public void testCreateWithLargeDescription() throws Exception {
        CreateProductRequest request = new CreateProductRequest(
                NAME, "a".repeat(2001), PRICE, CATEGORY_ID, IMAGE_URL);

        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    public void testCreateWithLargeImageUrl() throws Exception {
        CreateProductRequest request = new CreateProductRequest(
                NAME, DESCRIPTION, PRICE, CATEGORY_ID, "a".repeat(2049));

        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    public void testUpdateWithCorrectFields() throws Exception {
        when(productService.update(eq(PRODUCT_ID), any(UpdateProductRequest.class)))
                .thenReturn(createProductDto());

        mockMvc.perform(patch(API_PREFIX + "/" + PRODUCT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateProductRequest(NAME, DESCRIPTION, PRICE, CATEGORY_ID, IMAGE_URL, true))))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(PRODUCT_ID),
                        jsonPath("$.name").value(NAME)
                );

        verify(productService).update(eq(PRODUCT_ID), any(UpdateProductRequest.class));
        verifyNoMoreInteractions(productService);
    }

    @Test
    public void testUpdateWithWrongId() throws Exception {
        mockMvc.perform(patch(API_PREFIX + "/aaaa")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateProductRequest(NAME, DESCRIPTION, PRICE, CATEGORY_ID, IMAGE_URL, true))))
                .andExpectAll(status().isInternalServerError());

        verifyNoInteractions(productService);
    }

    @Test
    public void testUpdateWithLargeName() throws Exception {
        mockMvc.perform(patch(API_PREFIX + "/" + PRODUCT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateProductRequest("a".repeat(256), DESCRIPTION, PRICE, CATEGORY_ID, IMAGE_URL, true))))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    public void testUpdateWithLargeDescription() throws Exception {
        mockMvc.perform(patch(API_PREFIX + "/" + PRODUCT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateProductRequest(NAME, "a".repeat(2001), PRICE, CATEGORY_ID, IMAGE_URL, true))))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    public void testUpdateWithLargeImageUrl() throws Exception {
        mockMvc.perform(patch(API_PREFIX + "/" + PRODUCT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateProductRequest(NAME, DESCRIPTION, PRICE, CATEGORY_ID, "a".repeat(2049), true))))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    public void testUpdateWithPriceTooSmall() throws Exception {
        mockMvc.perform(patch(API_PREFIX + "/" + PRODUCT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateProductRequest(NAME, DESCRIPTION, new BigDecimal("0.00"), CATEGORY_ID, IMAGE_URL, true))))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    public void testUpdateWithNotFound() throws Exception {
        when(productService.update(eq(PRODUCT_ID), any(UpdateProductRequest.class)))
                .thenThrow(new NotFoundException(""));

        mockMvc.perform(patch(API_PREFIX + "/" + PRODUCT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateProductRequest(NAME, DESCRIPTION, PRICE, CATEGORY_ID, IMAGE_URL, true))))
                .andExpectAll(status().isNotFound());

        verify(productService).update(eq(PRODUCT_ID), any(UpdateProductRequest.class));
        verifyNoMoreInteractions(productService);
    }

    private ProductDto createProductDto() {
        return ProductDto.builder()
                .id(PRODUCT_ID)
                .name(NAME)
                .description(DESCRIPTION)
                .price(PRICE)
                .category(CategoryDto.builder()
                        .id(CATEGORY_ID)
                        .name("Category")
                        .description(null)
                        .build())
                .imageUrl(IMAGE_URL)
                .active(true)
                .build();
    }

    private CreateProductRequest createCreateRequest(String name, BigDecimal price) {
        return new CreateProductRequest(name, DESCRIPTION, price, CATEGORY_ID, IMAGE_URL);
    }
}