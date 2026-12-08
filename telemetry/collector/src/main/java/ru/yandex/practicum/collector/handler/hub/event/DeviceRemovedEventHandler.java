package ru.yandex.practicum.collector.handler.hub.event;

import jakarta.validation.Validator;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.collector.handler.hub.AbstractHubEventHandler;
import ru.yandex.practicum.collector.service.CollectorService;
import ru.yandex.practicum.grpc.telemetry.event.HubEventProto;

@Component
public class DeviceRemovedEventHandler extends AbstractHubEventHandler {
    public DeviceRemovedEventHandler(CollectorService collectorService, Validator validator) {
        super(collectorService, validator);
    }

    @Override
    public HubEventProto.PayloadCase getType() {
        return HubEventProto.PayloadCase.DEVICE_REMOVED;
    }
}
