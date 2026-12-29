package ru.yandex.practicum.inventory.exception;

import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.inventory.dto.UpdateInventoryRequest;
import ru.yandex.practicum.inventory.entity.Inventory;

import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class GlobalExceptionHandlerTest {
    private static final String THROWING_MESSAGE = "Throwing message";

    private static final String VALIDATION_MESSAGE = "Ошибка валидации";
    private static final String INTERNAL_ERROR_MESSAGE = "Внутренняя ошибка сервера";

    private static final String PRODUCT_ID_REQUIRED_MSG = "ID товара обязателен";
    private static final String QUANTITY_REQUIRED_MSG = "Количество обязательно";
    private static final String QUANTITY_NEGATIVE_MSG = "Количество не может быть отрицательным";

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
    public void testInsufficientStock() throws Exception {
        mockMvc.perform(get("/test/insufficient-stock"))
                .andExpectAll(
                        status().isConflict(),
                        jsonPath("$.status").value(HttpStatus.CONFLICT.value()),
                        jsonPath("$.message").value(THROWING_MESSAGE),
                        jsonPath("$.timestamp").exists(),
                        jsonPath("$.validationErrors").doesNotExist()
                );
    }

    @Test
    public void testOptimisticLock() throws Exception {
        mockMvc.perform(get("/test/optimistic-lock"))
                .andExpectAll(
                        status().isConflict(),
                        jsonPath("$.status").value(HttpStatus.CONFLICT.value()),
                        jsonPath("$.message").exists(),
                        jsonPath("$.timestamp").exists(),
                        jsonPath("$.validationErrors").doesNotExist()
                );
    }

    @Test
    public void testIllegalArgument() throws Exception {
        mockMvc.perform(get("/test/illegal-argument"))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(THROWING_MESSAGE),
                        jsonPath("$.timestamp").exists()
                );
    }

    @Test
    public void testInventoryQuantity() throws Exception {
        mockMvc.perform(get("/test/inventory-quantity"))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(THROWING_MESSAGE),
                        jsonPath("$.timestamp").exists()
                );
    }

    @Test
    public void testValidationWithNullProductId() throws Exception {
        String body = "{\"quantity\":100}";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(VALIDATION_MESSAGE),
                        jsonPath("$.timestamp").exists(),
                        jsonPath("$.validationErrors", hasKey("productId")),
                        jsonPath("$.validationErrors.productId").value(PRODUCT_ID_REQUIRED_MSG)
                );
    }

    @Test
    public void testValidationWithNullQuantity() throws Exception {
        String body = "{\"productId\":10}";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(VALIDATION_MESSAGE),
                        jsonPath("$.validationErrors", hasKey("quantity")),
                        jsonPath("$.validationErrors.quantity").value(QUANTITY_REQUIRED_MSG)
                );
    }

    @Test
    public void testValidationWithNegativeQuantity() throws Exception {
        String body = "{\"productId\":10,\"quantity\":-1}";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(VALIDATION_MESSAGE),
                        jsonPath("$.validationErrors", hasKey("quantity")),
                        jsonPath("$.validationErrors.quantity").value(QUANTITY_NEGATIVE_MSG)
                );
    }

    @Test
    public void testValidationWithMultipleErrors() throws Exception {
        String body = "{\"quantity\":-1}";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(VALIDATION_MESSAGE),
                        jsonPath("$.validationErrors", hasKey("productId")),
                        jsonPath("$.validationErrors", hasKey("quantity")),
                        jsonPath("$.validationErrors.productId").value(PRODUCT_ID_REQUIRED_MSG),
                        jsonPath("$.validationErrors.quantity").value(QUANTITY_NEGATIVE_MSG)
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

        @GetMapping("/insufficient-stock")
        public void throwInsufficientStock() {
            throw new InsufficientStockException(THROWING_MESSAGE);
        }

        @GetMapping("/optimistic-lock")
        public void throwOptimisticLock() {
            throw new ObjectOptimisticLockingFailureException(Inventory.class, 1L);
        }

        @GetMapping("/illegal-argument")
        public void throwIllegalArgument() {
            throw new IllegalArgumentException(THROWING_MESSAGE);
        }

        @GetMapping("/inventory-quantity")
        public void throwInventoryQuantity() {
            throw new InventoryQuantityException(THROWING_MESSAGE);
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
        public UpdateInventoryRequest withValidBody(@Valid @RequestBody UpdateInventoryRequest dto) {
            return dto;
        }
    }
}