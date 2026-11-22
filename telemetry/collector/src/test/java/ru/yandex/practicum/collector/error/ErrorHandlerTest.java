package ru.yandex.practicum.collector.error;

import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class ErrorHandlerTest {
    private static final String THROWING_MESSAGE = "Throwing message";
    private static final String BAD_REQUEST_REASON = "Incorrectly made request";
    private static final String NOT_FOUND_REASON = "The required object was not found";
    private static final String METHOD_NOT_ALLOWED_REASON = "This method is not allowed";
    private static final String UNSUPPORTED_MEDIA_TYPE_REASON = "This media type is unsupported";
    private static final String INTERNAL_SERVER_ERROR_REASON = "An unexcepted error occurred";
    private static final String INTERNAL_SERVER_ERROR_MESSAGE = "Sorry, an internal server error occurred";

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ErrorHandler errorHandler = new ErrorHandler();
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            mockMvc = MockMvcBuilders
                    .standaloneSetup(new ThrowingController())
                    .setControllerAdvice(errorHandler)
                    .setValidator(new SpringValidatorAdapter(validator))
                    .build();
        }
    }

    @Test
    void testHttpMessageNotReadable() throws Exception {
        String body = "{not a valid json body";

        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.error").value(HttpStatus.BAD_REQUEST.name()),
                        jsonPath("$.reason").value(BAD_REQUEST_REASON),
                        jsonPath("$.message", containsString("JSON parse error")),
                        result ->
                                jsonPath("$.path").value(result.getRequest().getRequestURI()).match(result),
                        jsonPath("$.timestamp").exists()
                );
    }

    @Test
    void testEmptyBody() throws Exception {
        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(""))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.error").value(HttpStatus.BAD_REQUEST.name()),
                        jsonPath("$.reason").value(BAD_REQUEST_REASON),
                        result ->
                                jsonPath("$.path").value(result.getRequest().getRequestURI()).match(result),
                        jsonPath("$.timestamp").exists()
                );
    }

    @Test
    void testValidationBlankField() throws Exception {
        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\"}"))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.status").value(HttpStatus.BAD_REQUEST.value()),
                        jsonPath("$.error").value(HttpStatus.BAD_REQUEST.name()),
                        jsonPath("$.reason").value(BAD_REQUEST_REASON),
                        jsonPath("$.message", containsString("Not empty")),
                        result ->
                                jsonPath("$.path").value(result.getRequest().getRequestURI()).match(result),
                        jsonPath("$.timestamp").exists()
                );
    }

    @Test
    void testValidationMultipleErrors() throws Exception {
        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"desc\":\"012345678910\"}"))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.reason").value(BAD_REQUEST_REASON),
                        jsonPath("$.message", containsString("Not empty")),
                        jsonPath("$.message", containsString("Max size - 10")),
                        result ->
                                jsonPath("$.path").value(result.getRequest().getRequestURI()).match(result),
                        jsonPath("$.timestamp").exists()
                );
    }

    @Test
    void testNoHandlerFound() throws Exception {
        mockMvc.perform(get("/test/unsupported-operation"))
                .andExpectAll(
                        status().isNotFound(),
                        jsonPath("$.status").value(HttpStatus.NOT_FOUND.value()),
                        jsonPath("$.error").value(HttpStatus.NOT_FOUND.name()),
                        jsonPath("$.reason").value(NOT_FOUND_REASON),
                        result ->
                                jsonPath("$.path").value(result.getRequest().getRequestURI()).match(result),
                        jsonPath("$.timestamp").exists()
                );
    }

    @Test
    void testMethodNotAllowed() throws Exception {
        mockMvc.perform(get("/test/valid-body"))
                .andExpectAll(
                        status().isMethodNotAllowed(),
                        jsonPath("$.status").value(HttpStatus.METHOD_NOT_ALLOWED.value()),
                        jsonPath("$.error").value(HttpStatus.METHOD_NOT_ALLOWED.name()),
                        jsonPath("$.reason").value(METHOD_NOT_ALLOWED_REASON),
                        result ->
                                jsonPath("$.path").value(result.getRequest().getRequestURI()).match(result),
                        jsonPath("$.timestamp").exists()
                );
    }

    @Test
    void testUnsupportedMediaType() throws Exception {
        mockMvc.perform(post("/test/valid-body")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("{\"name\":\"Name\"}"))
                .andExpectAll(
                        status().isUnsupportedMediaType(),
                        jsonPath("$.status").value(HttpStatus.UNSUPPORTED_MEDIA_TYPE.value()),
                        jsonPath("$.error").value(HttpStatus.UNSUPPORTED_MEDIA_TYPE.name()),
                        jsonPath("$.reason").value(UNSUPPORTED_MEDIA_TYPE_REASON),
                        result ->
                                jsonPath("$.path").value(result.getRequest().getRequestURI()).match(result),
                        jsonPath("$.timestamp").exists()
                );
    }

    @Test
    void testUnsupportedError() throws Exception {
        mockMvc.perform(get("/test/unsupported-error"))
                .andExpectAll(
                        status().isInternalServerError(),
                        jsonPath("$.status").value(HttpStatus.INTERNAL_SERVER_ERROR.value()),
                        jsonPath("$.error").value(HttpStatus.INTERNAL_SERVER_ERROR.name()),
                        jsonPath("$.reason").value(INTERNAL_SERVER_ERROR_REASON),
                        jsonPath("$.message", containsString(INTERNAL_SERVER_ERROR_MESSAGE)),
                        result ->
                                jsonPath("$.path").value(result.getRequest().getRequestURI()).match(result),
                        jsonPath("$.timestamp").exists()
                );
    }

    @RestController
    @RequestMapping("/test")
    static class ThrowingController {
        @PostMapping("/valid-body")
        TestDto withValidBody(@Valid @RequestBody TestDto testDto) {
            return testDto;
        }

        @GetMapping("/unsupported-error")
        void throwUnsupportedError() {
            throw new RuntimeException(THROWING_MESSAGE);
        }
    }

    @Data
    static class TestDto {
        @NotBlank(message = "Not empty")
        private String name;

        @Size(max = 10, message = "Max size - 10")
        private String desc;
    }
}