package ru.yandex.practicum.collector.error;

import java.time.Instant;

public record ApiError(
        int status,
        String error,
        String reason,
        String message,
        String path,
        Instant timestamp
) {
    public ApiError(int status, String error, String reason, String message, String path) {
        this(status, error, reason, message, path, Instant.now());
    }
}
