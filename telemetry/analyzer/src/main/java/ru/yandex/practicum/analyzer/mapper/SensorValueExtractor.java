package ru.yandex.practicum.analyzer.mapper;

import lombok.experimental.UtilityClass;
import ru.yandex.practicum.common.type.ConditionType;
import ru.yandex.practicum.kafka.telemetry.event.*;

@UtilityClass
public class SensorValueExtractor {
    public Integer extractSensorValue(ConditionType conditionType, Object data) {
        if (data == null) {
            return null;
        }

        return switch (conditionType) {
            case MOTION -> data instanceof MotionSensorEventAvro motion ? (motion.getMotion() ? 1 : 0) : null;
            case LUMINOSITY -> data instanceof LightSensorEventAvro light ? (light.getLuminosity()) : null;
            case HUMIDITY -> data instanceof ClimateSensorEventAvro climate ? (climate.getHumidity()) : null;
            case TEMPERATURE -> switch (data) {
                case TemperatureSensorEventAvro temperature -> temperature.getTemperatureC();
                case ClimateSensorEventAvro temperature -> temperature.getTemperatureC();
                default -> null;
            };
            case SWITCH -> data instanceof SwitchSensorEventAvro s ? (s.getState() ? 1 : 0) : null;
            case CO2LEVEL -> data instanceof ClimateSensorEventAvro climate ? (climate.getCo2Level()) : null;

        };
    }
}
