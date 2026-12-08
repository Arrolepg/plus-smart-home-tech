package ru.yandex.practicum.aggregator.mapper;

import lombok.experimental.UtilityClass;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorSnapshotAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorStateAvro;

import java.time.Instant;
import java.util.HashMap;

@UtilityClass
public class AggregatorMapper {
    public SensorStateAvro toSensorStateAvro(SensorEventAvro sensorEventAvro) {
        return SensorStateAvro.newBuilder()
                .setTimestamp(sensorEventAvro.getTimestamp())
                .setData(sensorEventAvro.getPayload())
                .build();
    }

    public SensorSnapshotAvro toSensorSnapshotAvro(String hubId, Instant timestamp) {
        return SensorSnapshotAvro.newBuilder()
                .setHubId(hubId)
                .setTimestamp(timestamp)
                .setSensorState(new HashMap<>())
                .build();
    }
}
