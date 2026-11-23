package ru.yandex.practicum.collector.dto.hub.abstrct;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.annotation.JsonTypeIdResolver;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import ru.yandex.practicum.collector.dto.hub.type.HubEventType;
import ru.yandex.practicum.collector.dto.hub.type.HubEventTypeIdResolver;

import java.time.Instant;

@Getter
@Setter
@ToString
@JsonTypeInfo(
        use = JsonTypeInfo.Id.CUSTOM,
        include = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "type",
        visible = true
)
@JsonTypeIdResolver(HubEventTypeIdResolver.class)
public abstract class HubEvent {
    @NotBlank(message = "The hub id field must be specified")
    private String hubId;

    @NotNull(message = "The timestamp field must be specified")
    private Instant timestamp = Instant.now();

    @NotNull(message = "The hub event type field must be specified")
    public abstract HubEventType getType();
}
