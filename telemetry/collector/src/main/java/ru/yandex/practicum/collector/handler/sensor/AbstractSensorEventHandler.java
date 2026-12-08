package ru.yandex.practicum.collector.handler.sensor;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import ru.yandex.practicum.collector.dto.sensor.abstrct.SensorEvent;
import ru.yandex.practicum.collector.mapper.CollectorMapper;
import ru.yandex.practicum.collector.service.CollectorService;
import ru.yandex.practicum.grpc.telemetry.event.SensorEventProto;

import java.util.Set;
import java.util.stream.Collectors;

public abstract class AbstractSensorEventHandler implements SensorEventHandler {
    protected final CollectorService collectorService;
    protected final Validator validator;

    protected AbstractSensorEventHandler(CollectorService collectorService, Validator validator) {
        this.collectorService = collectorService;
        this.validator = validator;
    }

    @Override
    public void handle(SensorEventProto sensorEventProto) {
        SensorEvent sensorEvent = CollectorMapper.toSensorEvent(sensorEventProto);
        validate(sensorEvent);
        collectorService.collectSensorEvent(sensorEvent);
    }

    private void validate(SensorEvent sensorEvent) {
        Set<ConstraintViolation<SensorEvent>> violations = validator.validate(sensorEvent);

        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                    .collect(Collectors.joining("; "));

            throw new ConstraintViolationException(message, violations);
        }
    }
}
