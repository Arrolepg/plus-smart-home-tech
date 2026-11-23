package ru.yandex.practicum.collector.dto.hub.inner;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import ru.yandex.practicum.collector.dto.hub.type.ConditionOperation;
import ru.yandex.practicum.collector.dto.hub.type.ConditionType;

@Getter
@Setter
@ToString
public class ScenarioCondition {
    @NotBlank(message = "The sensor field must be specified")
    private String sensorId;

    @NotNull(message = "The condition type field must be specified")
    private ConditionType type;

    @NotNull(message = "The condition operation field must be specified")
    private ConditionOperation operation;

    private Object value;
}
