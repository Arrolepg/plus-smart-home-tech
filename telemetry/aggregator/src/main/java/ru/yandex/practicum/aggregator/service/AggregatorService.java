package ru.yandex.practicum.aggregator.service;

import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorSnapshotAvro;

import java.util.Optional;

public interface AggregatorService {
    Optional<SensorSnapshotAvro> updateState(SensorEventAvro sensorEventAvro);
}
