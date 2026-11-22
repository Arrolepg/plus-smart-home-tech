package ru.yandex.practicum.collector.error;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class ErrorHandler {
    private static final String BAD_REQUEST_REASON = "Incorrectly made request";
    private static final String NOT_FOUND_REASON = "The required object was not found";
    private static final String INTERNAL_SERVER_ERROR_REASON = "An unexcepted error occurred";
    private static final String METHOD_NOT_ALLOWED_REASON = "This method is not allowed";
    private static final String UNSUPPORTED_MEDIA_TYPE_REASON = "This media type is unsupported";
    private static final String INTERNAL_SERVER_ERROR_MESSAGE = "Sorry, an internal server error occurred";

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleNotReadable(RuntimeException e, HttpServletRequest servletRequest) {
        return new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.name(),
                BAD_REQUEST_REASON,
                e.getMessage(),
                servletRequest.getRequestURI()
        );
    }

    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiError handleBind(BindException e, HttpServletRequest servletRequest) {
        return new ApiError(
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.name(),
                BAD_REQUEST_REASON,
                extractBindingMessage(e.getBindingResult()),
                servletRequest.getRequestURI()
        );
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiError handleNotFound(Exception e, HttpServletRequest servletRequest) {
        return new ApiError(
                HttpStatus.NOT_FOUND.value(),
                HttpStatus.NOT_FOUND.name(),
                NOT_FOUND_REASON,
                e.getMessage(),
                servletRequest.getRequestURI()
        );
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public ApiError handleNotAllowedMethod(Exception e, HttpServletRequest servletRequest) {
        return new ApiError(
                HttpStatus.METHOD_NOT_ALLOWED.value(),
                HttpStatus.METHOD_NOT_ALLOWED.name(),
                METHOD_NOT_ALLOWED_REASON,
                e.getMessage(),
                servletRequest.getRequestURI()
        );
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    @ResponseStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
    public ApiError handleUnsupportedMediaType(Exception e, HttpServletRequest servletRequest) {
        return new ApiError(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(),
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.name(),
                UNSUPPORTED_MEDIA_TYPE_REASON,
                e.getMessage(),
                servletRequest.getRequestURI()
        );
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiError handleInternalServerError(Exception e, HttpServletRequest servletRequest) {
        log.error("Unexpected error into {} {}", servletRequest.getMethod(), servletRequest.getRequestURI(), e);

        return new ApiError(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                HttpStatus.INTERNAL_SERVER_ERROR.name(),
                INTERNAL_SERVER_ERROR_REASON,
                INTERNAL_SERVER_ERROR_MESSAGE,
                servletRequest.getRequestURI()
        );
    }

    private String extractBindingMessage(BindingResult bindingResult) {
        return bindingResult.getAllErrors().stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .collect(Collectors.joining("; "));
    }
}
