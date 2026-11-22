package ru.yandex.practicum.collector.dto.sensor.type;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.DatabindContext;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.exc.InvalidTypeIdException;
import com.fasterxml.jackson.databind.jsontype.TypeIdResolver;
import ru.yandex.practicum.collector.dto.sensor.abstrct.SensorEvent;
import ru.yandex.practicum.collector.dto.sensor.event.*;

import java.io.IOException;
import java.util.Map;

public class SensorEventTypeIdResolver implements TypeIdResolver {
    private static final Map<SensorEventType, Class<? extends SensorEvent>> ALLOWED_TYPES = Map.of(
            SensorEventType.CLIMATE_SENSOR_EVENT, ClimateSensorEvent.class,
            SensorEventType.LIGHT_SENSOR_EVENT, LightSensorEvent.class,
            SensorEventType.MOTION_SENSOR_EVENT, MotionSensorEvent.class,
            SensorEventType.SWITCH_SENSOR_EVENT, SwitchSensorEvent.class,
            SensorEventType.TEMPERATURE_SENSOR_EVENT, TemperatureSensorEvent.class
    );

    @Override
    public void init(JavaType javaType) {}

    @Override
    public String idFromValue(Object o) {
        return ((SensorEvent) o).getType().name();
    }

    @Override
    public String idFromValueAndType(Object o, Class<?> aClass) {
        return idFromValue(o);
    }

    @Override
    public String idFromBaseType() {
        throw new IllegalStateException("Default type has no concrete id");
    }

    @Override
    public JavaType typeFromId(DatabindContext databindContext, String id) throws IOException {
        SensorEventType eventType;
        try {
            eventType = SensorEventType.valueOf(id);
        } catch (IllegalArgumentException e) {
            throw new InvalidTypeIdException(
                    null,
                    "Unknown sensor event type = " + id,
                    databindContext.constructType(SensorEvent.class),
                    id);
        }
        Class<? extends SensorEvent> sensorEventClass = ALLOWED_TYPES.get(eventType);
        if (sensorEventClass == null) {
            throw new InvalidTypeIdException(
                    null,
                    "No class mapped for type = " + id,
                    databindContext.constructType(SensorEvent.class),
                    id);
        }

        return databindContext.constructType(sensorEventClass);
    }

    @Override
    public String getDescForKnownTypeIds() {
        return "Known sensor event types = " + ALLOWED_TYPES.keySet();
    }

    @Override
    public JsonTypeInfo.Id getMechanism() {
        return JsonTypeInfo.Id.CUSTOM;
    }
}
