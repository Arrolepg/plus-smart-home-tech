package ru.yandex.practicum.collector.dto.hub.event;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import ru.yandex.practicum.collector.dto.hub.abstrct.HubEvent;
import ru.yandex.practicum.collector.dto.hub.type.DeviceType;

@Getter
@Setter
@ToString(callSuper = true)
public class DeviceAddedEvent extends HubEvent {
    @NotBlank(message = "The id field must be specified")
    private String id;

    @NotNull(message = "The device type field must be specified")
    private DeviceType deviceType;
}
