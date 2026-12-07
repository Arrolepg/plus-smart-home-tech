package ru.yandex.practicum.analyzer.handler;

import org.apache.avro.specific.SpecificRecord;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;

public interface HubEventHandler {
    Class<? extends SpecificRecord> getPayloadType();

    void handle(HubEventAvro hubEventAvro);
}
