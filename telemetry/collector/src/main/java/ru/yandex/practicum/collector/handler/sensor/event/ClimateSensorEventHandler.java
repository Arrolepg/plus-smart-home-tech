package ru.yandex.practicum.collector.handler.sensor.event;

import jakarta.validation.Validator;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.collector.handler.sensor.AbstractSensorEventHandler;
import ru.yandex.practicum.collector.service.CollectorService;
import ru.yandex.practicum.grpc.telemetry.event.SensorEventProto;

@Component
public class ClimateSensorEventHandler extends AbstractSensorEventHandler {
    public ClimateSensorEventHandler(CollectorService collectorService, Validator validator) {
        super(collectorService, validator);
    }

    @Override
    public SensorEventProto.PayloadCase getType() {
        return SensorEventProto.PayloadCase.CLIMATE_SENSOR;
    }
}
