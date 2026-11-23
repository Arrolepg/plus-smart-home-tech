package ru.yandex.practicum.collector.dto.hub.inner;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import ru.yandex.practicum.collector.dto.hub.type.ActionType;

@Getter
@Setter
@ToString
public class DeviceAction {
    @NotBlank(message = "The sensor id field must be specified")
    private String sensorId;

    @NotNull(message = "The action type field must be specified")
    private ActionType type;

    private Integer value;
}
