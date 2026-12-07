package ru.yandex.practicum.analyzer.service.hub;

import lombok.extern.slf4j.Slf4j;
import org.apache.avro.specific.SpecificRecord;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.analyzer.handler.HubEventHandler;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class HubEventServiceImpl implements HubEventService {
    private final Map<Class<? extends SpecificRecord>, HubEventHandler> handlers;

    public HubEventServiceImpl(Set<HubEventHandler> handlers) {
        this.handlers = handlers.stream()
                .collect(Collectors.toMap(HubEventHandler::getPayloadType, Function.identity()));
    }

    @Override
    public void process(HubEventAvro hubEventAvro) {
        if (hubEventAvro.getPayload() == null) {
            log.warn("Event for hub with id = {} has null payload", hubEventAvro.getHubId());

            return;
        }

        Class<?> payloadType = hubEventAvro.getPayload().getClass();
        HubEventHandler handler = handlers.get(payloadType);

        if (handler == null) {
            log.warn("No handler found for payload type = {}", payloadType.getName());

            return;
        }

        handler.handle(hubEventAvro);
    }
}
