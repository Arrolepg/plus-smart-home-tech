package ru.yandex.practicum.analyzer.service.snapshot;

import ru.yandex.practicum.kafka.telemetry.event.SensorSnapshotAvro;

public interface SnapshotAnalyzerService {
    void analyze(SensorSnapshotAvro sensorSnapshotAvro);
}
