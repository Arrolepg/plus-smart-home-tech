package ru.yandex.practicum.collector.handler.sensor;

import ru.yandex.practicum.grpc.telemetry.event.SensorEventProto;

public interface SensorEventHandler {
    SensorEventProto.PayloadCase getType();
    void handle(SensorEventProto sensorEventProto);
}
