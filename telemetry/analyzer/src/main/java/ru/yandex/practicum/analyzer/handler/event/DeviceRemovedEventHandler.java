package ru.yandex.practicum.analyzer.handler.event;

import lombok.RequiredArgsConstructor;
import org.apache.avro.specific.SpecificRecord;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.analyzer.handler.HubEventHandler;
import ru.yandex.practicum.analyzer.repository.SensorRepository;
import ru.yandex.practicum.kafka.telemetry.event.DeviceRemovedEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;

@Component
@RequiredArgsConstructor
public class DeviceRemovedEventHandler implements HubEventHandler {
    private final SensorRepository sensorRepository;

    @Override
    public Class<? extends SpecificRecord> getPayloadType() {
        return DeviceRemovedEventAvro.class;
    }

    @Override
    @Transactional
    public void handle(HubEventAvro hubEventAvro) {
        DeviceRemovedEventAvro payload = (DeviceRemovedEventAvro) hubEventAvro.getPayload();

        String sensorId = payload.getId();
        if (sensorRepository.existsById(sensorId)) {
            sensorRepository.deleteById(sensorId);
        }
    }
}
