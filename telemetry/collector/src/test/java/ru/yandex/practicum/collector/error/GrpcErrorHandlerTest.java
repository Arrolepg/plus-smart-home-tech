package ru.yandex.practicum.collector.error;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class GrpcErrorHandlerTest {
    private static final String CONSTRAINT_MESSAGE = "The id field must be specified";
    private static final String ILLEGAL_ARGUMENT_MESSAGE = "No handler found for payload: ERROR";
    private static final String ILLEGAL_STATE_MESSAGE = "Not allowed sensor event type";
    private static final String INTERNAL_MESSAGE = "Internal server error";

    private final GrpcErrorHandler handler = new GrpcErrorHandler();

    @Test
    void testHandleConstraintViolation() {
        ConstraintViolationException e =
                new ConstraintViolationException(CONSTRAINT_MESSAGE, null);

        StatusRuntimeException result = handler.handleConstraintViolation(e);

        assertThat(result.getStatus().getCode()).isEqualTo(Status.Code.INVALID_ARGUMENT);
        assertThat(result.getStatus().getDescription())
                .isEqualTo(CONSTRAINT_MESSAGE);
        assertThat(result.getStatus().getCause()).isSameAs(e);
    }

    @Test
    void testHandleIllegalArgument() {
        IllegalArgumentException e = new IllegalArgumentException(ILLEGAL_ARGUMENT_MESSAGE);

        StatusRuntimeException result = handler.handleIllegalArgument(e);

        assertThat(result.getStatus().getCode()).isEqualTo(Status.Code.INVALID_ARGUMENT);
        assertThat(result.getStatus().getDescription())
                .isEqualTo(ILLEGAL_ARGUMENT_MESSAGE);
        assertThat(result.getStatus().getCause()).isSameAs(e);
    }

    @Test
    void testHandleIllegalState() {
        IllegalStateException e = new IllegalStateException(ILLEGAL_STATE_MESSAGE);

        StatusRuntimeException result = handler.handleIllegalState(e);

        assertThat(result.getStatus().getCode()).isEqualTo(Status.Code.FAILED_PRECONDITION);
        assertThat(result.getStatus().getDescription())
                .isEqualTo(ILLEGAL_STATE_MESSAGE);
    }

    @Test
    void testHandleException() {
        RuntimeException e = new RuntimeException("TEST");

        StatusRuntimeException result = handler.handleException(e);

        assertThat(result.getStatus().getCode()).isEqualTo(Status.Code.INTERNAL);
        assertThat(result.getStatus().getDescription()).isEqualTo(INTERNAL_MESSAGE);
        assertThat(result.getStatus().getDescription()).doesNotContain("TEST");
    }
}