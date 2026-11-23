package ru.yandex.practicum.collector.dto.hub.event;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import ru.yandex.practicum.collector.dto.hub.abstrct.HubEvent;
import ru.yandex.practicum.collector.dto.hub.inner.DeviceAction;
import ru.yandex.practicum.collector.dto.hub.inner.ScenarioCondition;
import ru.yandex.practicum.collector.dto.hub.type.HubEventType;

import java.util.List;

@Getter
@Setter
@ToString(callSuper = true)
public class ScenarioAddedEvent extends HubEvent {
    @NotBlank(message = "The name field must be specified")
    @Size(min = 3, message = "Min length of name field - 3 symbols")
    private String name;

    @Valid
    @NotEmpty(message = "The conditions field must be specified")
    private List<ScenarioCondition> conditions;

    @Valid
    @NotEmpty(message = "The actions field must be specified")
    private List<DeviceAction> actions;

    @Override
    public HubEventType getType() {
        return HubEventType.SCENARIO_ADDED;
    }
}
