package ru.yandex.practicum.order.exception;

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
import ru.yandex.practicum.order.dto.CreateOrderRequest;

import static org.hamcrest.Matchers.hasKey;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class GlobalExceptionHandlerTest {
    private static final String THROWING_MESSAGE = "Throwing message";

    private static final String VALIDATION_MESSAGE = "Ошибка валидации";
    private static final String INTERNAL_ERROR_MESSAGE = "Внутренняя ошибка сервера";

    private static final String CUSTOMER_NAME_REQUIRED_MSG = "Имя покупателя обязательно";
    private static final String CUSTOMER_EMAIL_REQUIRED_MSG = "Email обязателен";
    private static final String CUSTOMER_EMAIL_INVALID_MSG = "Некорректный формат email";
    private static final String ITEMS_EMPTY_MSG = "Заказ должен содержать хотя бы один товар";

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
    public void testValidationWithBlankCustomerName() throws Exception {
        String body = "{\"customerEmail\":\"user@example.com\",\"items\":[{\"productId\":1,\"productName\":\"P\",\"quantity\":1,\"price\":10.00}]}";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(VALIDATION_MESSAGE),
                        jsonPath("$.timestamp").exists(),
                        jsonPath("$.validationErrors", hasKey("customerName")),
                        jsonPath("$.validationErrors.customerName").value(CUSTOMER_NAME_REQUIRED_MSG)
                );
    }

    @Test
    public void testValidationWithInvalidEmail() throws Exception {
        String body = "{\"customerName\":\"Name\",\"customerEmail\":\"invalid\",\"items\":[{\"productId\":1,\"productName\":\"P\",\"quantity\":1,\"price\":10.00}]}";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(VALIDATION_MESSAGE),
                        jsonPath("$.validationErrors", hasKey("customerEmail")),
                        jsonPath("$.validationErrors.customerEmail").value(CUSTOMER_EMAIL_INVALID_MSG)
                );
    }

    @Test
    public void testValidationWithEmptyItems() throws Exception {
        String body = "{\"customerName\":\"Name\",\"customerEmail\":\"user@example.com\",\"items\":[]}";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(VALIDATION_MESSAGE),
                        jsonPath("$.validationErrors", hasKey("items")),
                        jsonPath("$.validationErrors.items").value(ITEMS_EMPTY_MSG)
                );
    }

    @Test
    public void testValidationWithMultipleErrors() throws Exception {
        String body = "{\"items\":[]}";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(VALIDATION_MESSAGE),
                        jsonPath("$.validationErrors", hasKey("customerName")),
                        jsonPath("$.validationErrors", hasKey("customerEmail")),
                        jsonPath("$.validationErrors", hasKey("items")),
                        jsonPath("$.validationErrors.customerName").value(CUSTOMER_NAME_REQUIRED_MSG),
                        jsonPath("$.validationErrors.customerEmail").value(CUSTOMER_EMAIL_REQUIRED_MSG),
                        jsonPath("$.validationErrors.items").value(ITEMS_EMPTY_MSG)
                );
    }

    @Test
    public void testValidationWithInvalidItem() throws Exception {
        String body = "{\"customerName\":\"Name\",\"customerEmail\":\"user@example.com\",\"items\":[{\"productName\":\"P\",\"quantity\":1,\"price\":10.00}]}";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.message").value(VALIDATION_MESSAGE),
                        jsonPath("$.validationErrors", hasKey("items[0].productId"))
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

    @Test
    public void testHttpMessageNotReadableFallsToGeneralHandler() throws Exception {
        String body = "{not a valid json";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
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

        @GetMapping("/unsupported-error")
        public void throwUnsupported() {
            throw new RuntimeException(THROWING_MESSAGE);
        }

        @GetMapping("/path/{id}")
        public Long withPath(@PathVariable Long id) {
            return id;
        }

        @PostMapping("/valid-body")
        public CreateOrderRequest withValidBody(@Valid @RequestBody CreateOrderRequest dto) {
            return dto;
        }
    }
}