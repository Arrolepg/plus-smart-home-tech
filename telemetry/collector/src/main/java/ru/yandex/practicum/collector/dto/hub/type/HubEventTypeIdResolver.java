package ru.yandex.practicum.collector.dto.hub.type;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.DatabindContext;
import com.fasterxml.jackson.databind.JavaType;
import com.fasterxml.jackson.databind.exc.InvalidTypeIdException;
import com.fasterxml.jackson.databind.jsontype.TypeIdResolver;
import ru.yandex.practicum.collector.dto.hub.abstrct.HubEvent;
import ru.yandex.practicum.collector.dto.hub.event.DeviceAddedEvent;
import ru.yandex.practicum.collector.dto.hub.event.DeviceRemovedEvent;
import ru.yandex.practicum.collector.dto.hub.event.ScenarioAddedEvent;
import ru.yandex.practicum.collector.dto.hub.event.ScenarioRemovedEvent;
import ru.yandex.practicum.collector.dto.sensor.abstrct.SensorEvent;

import java.io.IOException;
import java.util.Map;

public class HubEventTypeIdResolver implements TypeIdResolver {
    private static final Map<HubEventType, Class<? extends HubEvent>> ALLOWED_TYPES = Map.of(
            HubEventType.DEVICE_ADDED, DeviceAddedEvent.class,
            HubEventType.DEVICE_REMOVED, DeviceRemovedEvent.class,
            HubEventType.SCENARIO_ADDED, ScenarioAddedEvent.class,
            HubEventType.SCENARIO_REMOVED, ScenarioRemovedEvent.class
    );

    @Override
    public void init(JavaType javaType) {}

    @Override
    public String idFromValue(Object o) {
        return ((HubEvent) o).getType().name();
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
        HubEventType eventType;
        try {
            eventType = HubEventType.valueOf(id);
        } catch (IllegalArgumentException e) {
            throw new InvalidTypeIdException(
                    null,
                    "Unknown hub event type = " + id,
                    databindContext.constructType(SensorEvent.class),
                    id);
        }
        Class<? extends HubEvent> hubEventClass = ALLOWED_TYPES.get(eventType);
        if (hubEventClass == null) {
            throw new InvalidTypeIdException(
                    null,
                    "No class mapped for type = " + id,
                    databindContext.constructType(SensorEvent.class),
                    id);
        }

        return databindContext.constructType(hubEventClass);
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
