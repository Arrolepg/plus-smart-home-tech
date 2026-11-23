package ru.yandex.practicum.collector.dto.hub.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import ru.yandex.practicum.collector.dto.hub.abstrct.HubEvent;
import ru.yandex.practicum.collector.dto.hub.type.HubEventType;

@Getter
@Setter
@ToString(callSuper = true)
public class ScenarioRemovedEvent extends HubEvent {
    @NotBlank(message = "The name field must be specified")
    @Size(min = 3, message = "Min length of name field - 3 symbols")
    private String name;

    @Override
    public HubEventType getType() {
        return HubEventType.SCENARIO_REMOVED;
    }
}
