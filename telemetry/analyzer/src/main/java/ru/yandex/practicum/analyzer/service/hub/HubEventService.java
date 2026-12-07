package ru.yandex.practicum.analyzer.service.hub;

import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;

public interface HubEventService {
    void process(HubEventAvro hubEventAvro);
}
