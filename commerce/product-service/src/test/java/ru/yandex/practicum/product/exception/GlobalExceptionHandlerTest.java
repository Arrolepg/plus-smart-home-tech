package ru.yandex.practicum.product.exception;

import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.product.dto.CreateCategoryRequest;

import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class GlobalExceptionHandlerTest {
    private static final String THROWING_MESSAGE = "Throwing message";

    private static final String VALIDATION_MESSAGE = "Ошибка валидации";
    private static final String INTERNAL_ERROR_MESSAGE = "Внутренняя ошибка сервера";

    private static final String NAME_REQUIRED_MSG = "Название категории обязательно";
    private static final String NAME_SIZE_MSG = "Название категории не может быть длиннее 255 символов";
    private static final String DESCRIPTION_SIZE_MSG = "Описание не может быть длиннее 500 символов";

    private MockMvc mockMvc;

    @BeforeEach
    public void setUp() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            mockMvc = MockMvcBuilders
                    .standaloneSetup(new ThrowingController())
                    .setControllerAdvice(handler)
                    .setValidator(new SpringValidatorAdapter(validator))
                    .build();
        }
    }

    @Test
    public void testNotFound() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpectAll(
                        status().isNotFound(),
                        jsonPath("$.status").value(HttpStatus.NOT_FOUND.value()),
                        jsonPath("$.message").value(THROWING_MESSAGE),
                        jsonPath("$.timestamp").exists(),
                        jsonPath("$.validationErrors").doesNotExist()
                );
    }

    @Test
    public void testAlreadyExists() throws Exception {
        mockMvc.perform(get("/test/already-exists"))
                .andExpectAll(
                        status().isConflict(),
                        jsonPath("$.status").value(HttpStatus.CONFLICT.value()),
                        jsonPath("$.message").value(THROWING_MESSAGE),
                        jsonPath("$.timestamp").exists(),
                        jsonPath("$.validationErrors").doesNotExist()
                );
    }

    @Test
    public void testValidationWithBlankName() throws Exception {
        String body = "{\"name\":\"\"}";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(VALIDATION_MESSAGE),
                        jsonPath("$.timestamp").exists(),
                        jsonPath("$.validationErrors", hasKey("name")),
                        jsonPath("$.validationErrors.name").value(NAME_REQUIRED_MSG)
                );
    }

    @Test
    public void testValidationWithLargeName() throws Exception {
        String body = "{\"name\":\"" + "a".repeat(256) + "\"}";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(VALIDATION_MESSAGE),
                        jsonPath("$.validationErrors.name").value(NAME_SIZE_MSG)
                );
    }

    @Test
    public void testValidationWithLargeDescription() throws Exception {
        String body = "{\"name\":\"ok\",\"description\":\"" + "a".repeat(501) + "\"}";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(VALIDATION_MESSAGE),
                        jsonPath("$.validationErrors.description").value(DESCRIPTION_SIZE_MSG)
                );
    }

    @Test
    public void testValidationWithMultipleErrors() throws Exception {
        String body = "{\"name\":\"\",\"description\":\"" + "a".repeat(501) + "\"}";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(VALIDATION_MESSAGE),
                        jsonPath("$.validationErrors", hasKey("name")),
                        jsonPath("$.validationErrors", hasKey("description")),
                        jsonPath("$.validationErrors.name").value(NAME_REQUIRED_MSG),
                        jsonPath("$.validationErrors.description").value(DESCRIPTION_SIZE_MSG)
                );
    }

    @Test
    public void testHttpMessageNotReadable() throws Exception {
        String body = "{not a valid json body";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isInternalServerError(),
                        jsonPath("$.status").value(HttpStatus.INTERNAL_SERVER_ERROR.value()),
                        jsonPath("$.message").value(INTERNAL_ERROR_MESSAGE)
                );
    }

    @Test
    public void testUnsupportedError() throws Exception {
        mockMvc.perform(get("/test/unsupported-error"))
                .andExpectAll(
                        status().isInternalServerError(),
                        jsonPath("$.status").value(HttpStatus.INTERNAL_SERVER_ERROR.value()),
                        jsonPath("$.message").value(INTERNAL_ERROR_MESSAGE),
                        jsonPath("$.timestamp").exists(),
                        jsonPath("$.validationErrors").doesNotExist()
                );
    }

    @Test
    public void testMethodArgumentTypeMismatchFallsToGeneralHandler() throws Exception {
        mockMvc.perform(get("/test/path/incorrect-id"))
                .andExpectAll(
                        status().isInternalServerError(),
                        jsonPath("$.status").value(HttpStatus.INTERNAL_SERVER_ERROR.value()),
                        jsonPath("$.message").value(INTERNAL_ERROR_MESSAGE)
                );
    }

    @RestController
    @RequestMapping("/test")
    static class ThrowingController {
        @GetMapping("/not-found")
        public void throwNotFound() {
            throw new NotFoundException(THROWING_MESSAGE);
        }

        @GetMapping("/already-exists")
        public void throwAlreadyExists() {
            throw new AlreadyExistsException(THROWING_MESSAGE);
        }

        @GetMapping("/unsupported-error")
        public void throwUnsupported() {
            throw new RuntimeException(THROWING_MESSAGE);
        }

        @GetMapping("/path/{id}")
        public Long withPath(@PathVariable Long id) {
            return id;
        }

        @PostMapping("/valid-body")
        public CreateCategoryRequest withValidBody(@Valid @RequestBody CreateCategoryRequest dto) {
            return dto;
        }
    }
}