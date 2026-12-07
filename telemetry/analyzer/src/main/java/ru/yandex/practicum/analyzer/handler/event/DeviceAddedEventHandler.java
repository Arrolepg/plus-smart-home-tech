package ru.yandex.practicum.analyzer.handler.event;

import lombok.RequiredArgsConstructor;
import org.apache.avro.specific.SpecificRecord;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.analyzer.handler.HubEventHandler;
import ru.yandex.practicum.analyzer.mapper.HubEventMapper;
import ru.yandex.practicum.analyzer.repository.SensorRepository;
import ru.yandex.practicum.kafka.telemetry.event.DeviceAddedEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;

@Component
@RequiredArgsConstructor
public class DeviceAddedEventHandler implements HubEventHandler {
    private final SensorRepository sensorRepository;

    @Override
    public Class<? extends SpecificRecord> getPayloadType() {
        return DeviceAddedEventAvro.class;
    }

    @Override
    @Transactional
    public void handle(HubEventAvro hubEventAvro) {
        DeviceAddedEventAvro payload = (DeviceAddedEventAvro) hubEventAvro.getPayload();

        if (!sensorRepository.existsById(payload.getId())) {
            sensorRepository.save(HubEventMapper.toSensor(payload, hubEventAvro.getHubId()));
        }
    }
}
