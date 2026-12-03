package ru.yandex.practicum.aggregator.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.aggregator.mapper.AggregatorMapper;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorSnapshotAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorStateAvro;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
public class AggregatorServiceImpl implements AggregatorService {
    private final Map<String, SensorSnapshotAvro> snapshots = new HashMap<>();

    @Override
    public Optional<SensorSnapshotAvro> updateState(SensorEventAvro sensorEventAvro) {
        String hubId = sensorEventAvro.getHubId();
        String sensorId = sensorEventAvro.getId();
        Instant timestamp = sensorEventAvro.getTimestamp();

        SensorSnapshotAvro snapshotAvro = snapshots.computeIfAbsent(
                hubId, id -> AggregatorMapper.toSensorSnapshotAvro(id, timestamp)
        );

        SensorStateAvro oldState = snapshotAvro.getSensorState().get(sensorId);
        if (oldState != null) {
            if (oldState.getTimestamp().isAfter(timestamp)) {
                log.debug("Event from sensor with id = {} is older", sensorId);

                return Optional.empty();
            }
            if (oldState.getData().equals(sensorEventAvro.getPayload())) {
                log.debug("Sensor state with id = {} not changed", sensorId);

                return Optional.empty();
            }
        }

        SensorStateAvro newState = AggregatorMapper.toSensorStateAvro(sensorEventAvro);
        snapshotAvro.getSensorState().put(sensorId, newState);
        snapshotAvro.setTimestamp(timestamp);

        log.debug("Snapshot for hub with id = {} updated", hubId);

        return Optional.of(snapshotAvro);
    }
}
