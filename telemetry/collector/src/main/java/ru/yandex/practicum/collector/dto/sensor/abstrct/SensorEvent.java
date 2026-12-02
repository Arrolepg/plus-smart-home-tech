package ru.yandex.practicum.collector.dto.sensor.abstrct;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;

@Getter
@Setter
@ToString
public abstract class SensorEvent {
    @NotBlank(message = "The id field must be specified")
    private String id;

    @NotBlank(message = "The hub id field must be specified")
    private String hubId;

    @NotNull(message = "The timestamp field must be specified")
    private Instant timestamp = Instant.now();
}
