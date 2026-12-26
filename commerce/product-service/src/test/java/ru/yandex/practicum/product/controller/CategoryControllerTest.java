package ru.yandex.practicum.product.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.product.dto.CategoryDto;
import ru.yandex.practicum.product.dto.CreateCategoryRequest;
import ru.yandex.practicum.product.exception.AlreadyExistsException;
import ru.yandex.practicum.product.exception.NotFoundException;
import ru.yandex.practicum.product.service.CategoryService;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
public class CategoryControllerTest {
    private static final String API_PREFIX = "/api/categories";
    private static final Long CATEGORY_ID = 1L;
    private static final String NAME = "Name";
    private static final String DESCRIPTION = "Description";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CategoryService categoryService;

    @Test
    public void testFindAll() throws Exception {
        when(categoryService.findAll()).thenReturn(List.of(createCategoryDto()));

        mockMvc.perform(get(API_PREFIX))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(CATEGORY_ID),
                        jsonPath("$[0].name").value(NAME)
                );

        verify(categoryService).findAll();
        verifyNoMoreInteractions(categoryService);
    }

    @Test
    public void testFindByIdWithCorrectParam() throws Exception {
        when(categoryService.findById(eq(CATEGORY_ID))).thenReturn(createCategoryDto());

        mockMvc.perform(get(API_PREFIX + "/" + CATEGORY_ID))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.id").value(CATEGORY_ID),
                        jsonPath("$.name").value(NAME),
                        jsonPath("$.description").value(DESCRIPTION)
                );

        verify(categoryService).findById(eq(CATEGORY_ID));
        verifyNoMoreInteractions(categoryService);
    }

    @Test
    public void testFindByIdWithNotFound() throws Exception {
        when(categoryService.findById(eq(CATEGORY_ID))).thenThrow(new NotFoundException(""));

        mockMvc.perform(get(API_PREFIX + "/" + CATEGORY_ID))
                .andExpectAll(status().isNotFound());

        verify(categoryService).findById(eq(CATEGORY_ID));
        verifyNoMoreInteractions(categoryService);
    }

    @Test
    public void testFindByIdWithWrongParam() throws Exception {
        mockMvc.perform(get(API_PREFIX + "/aaaa"))
                .andExpectAll(status().isInternalServerError());

        verifyNoInteractions(categoryService);
    }

    @Test
    public void testCreateWithCorrectFields() throws Exception {
        when(categoryService.create(any(CreateCategoryRequest.class))).thenReturn(createCategoryDto());

        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCreateRequest(NAME, DESCRIPTION))))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.id").value(CATEGORY_ID),
                        jsonPath("$.name").value(NAME)
                );

        verify(categoryService).create(any(CreateCategoryRequest.class));
        verifyNoMoreInteractions(categoryService);
    }

    @Test
    public void testCreateWithBlankNameField() throws Exception {
        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCreateRequest("", DESCRIPTION))))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(categoryService);
    }

    @Test
    public void testCreateWithLargeNameField() throws Exception {
        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createCreateRequest("a".repeat(256), DESCRIPTION))))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(categoryService);
    }

    @Test
    public void testCreateWithLargeDescriptionField() throws Exception {
        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                createCreateRequest(NAME, "a".repeat(501)))))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(categoryService);
    }

    @Test
    public void testCreateWithExistNameField() throws Exception {
        when(categoryService.create(any(CreateCategoryRequest.class)))
                .thenThrow(new AlreadyExistsException(""));

        mockMvc.perform(post(API_PREFIX)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createCreateRequest(NAME, DESCRIPTION))))
                .andExpectAll(status().isConflict());

        verify(categoryService).create(any(CreateCategoryRequest.class));
        verifyNoMoreInteractions(categoryService);
    }

    private CategoryDto createCategoryDto() {
        return CategoryDto.builder()
                .id(CATEGORY_ID)
                .name(NAME)
                .description(DESCRIPTION)
                .build();
    }

    private CreateCategoryRequest createCreateRequest(String name, String description) {
        return new CreateCategoryRequest(name, description);
    }
}