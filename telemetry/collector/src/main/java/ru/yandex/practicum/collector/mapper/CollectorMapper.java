package ru.yandex.practicum.collector.mapper;

import lombok.experimental.UtilityClass;
import ru.yandex.practicum.collector.dto.hub.abstrct.HubEvent;
import ru.yandex.practicum.collector.dto.hub.event.DeviceAddedEvent;
import ru.yandex.practicum.collector.dto.hub.event.DeviceRemovedEvent;
import ru.yandex.practicum.collector.dto.hub.event.ScenarioAddedEvent;
import ru.yandex.practicum.collector.dto.hub.event.ScenarioRemovedEvent;
import ru.yandex.practicum.collector.dto.hub.inner.DeviceAction;
import ru.yandex.practicum.collector.dto.hub.inner.ScenarioCondition;
import ru.yandex.practicum.collector.dto.sensor.abstrct.SensorEvent;
import ru.yandex.practicum.collector.dto.sensor.event.*;
import ru.yandex.practicum.kafka.telemetry.event.*;

import java.util.List;

@UtilityClass
public class CollectorMapper {
    public SensorEventAvro toSensorEventAvro(SensorEvent sensorEvent) {
        return SensorEventAvro.newBuilder()
                .setId(sensorEvent.getId())
                .setHubId(sensorEvent.getHubId())
                .setTimestamp(sensorEvent.getTimestamp())
                .setPayload(toSensorEventAvroPayload(sensorEvent))
                .build();
    }

    public HubEventAvro toHubEventAvro(HubEvent hubEvent) {
        return HubEventAvro.newBuilder()
                .setHubId(hubEvent.getHubId())
                .setTimestamp(hubEvent.getTimestamp())
                .setPayload(toHubEventAvroPayload(hubEvent))
                .build();
    }

    private Object toSensorEventAvroPayload(SensorEvent sensorEvent) {
        return switch (sensorEvent) {
            case ClimateSensorEvent event -> ClimateSensorEventAvro.newBuilder()
                    .setTemperatureC(event.getTemperatureC())
                    .setHumidity(event.getHumidity())
                    .setCo2Level(event.getCo2Level())
                    .build();
            case LightSensorEvent event -> LightSensorEventAvro.newBuilder()
                    .setLinkQuality(event.getLinkQuality())
                    .setLuminosity(event.getLuminosity())
                    .build();
            case MotionSensorEvent event -> MotionSensorEventAvro.newBuilder()
                    .setLinkQuality(event.getLinkQuality())
                    .setMotion(event.getMotion())
                    .setVoltage(event.getVoltage())
                    .build();
            case SwitchSensorEvent event -> SwitchSensorEventAvro.newBuilder()
                    .setState(event.getState())
                    .build();
            case TemperatureSensorEvent event -> TemperatureSensorEventAvro.newBuilder()
                    .setTemperatureC(event.getTemperatureC())
                    .setTemperatureF(event.getTemperatureF())
                    .build();
            default -> throw new IllegalStateException(
                    "Not allowed sensor event type: " + sensorEvent.getClass().getName()
            );
        };
    }

    private Object toHubEventAvroPayload(HubEvent hubEvent) {
        return switch (hubEvent) {
            case DeviceAddedEvent event -> DeviceAddedEventAvro.newBuilder()
                    .setId(event.getId())
                    .setType(DeviceTypeAvro.valueOf(event.getDeviceType().name()))
                    .build();
            case DeviceRemovedEvent event -> DeviceRemovedEventAvro.newBuilder()
                    .setId(event.getId())
                    .build();
            case ScenarioAddedEvent event -> ScenarioAddedEventAvro.newBuilder()
                    .setName(event.getName())
                    .setConditions(toListScenarioConditionAvro(event.getConditions()))
                    .setActions(toListDeviceActionAvro(event.getActions()))
                    .build();
            case ScenarioRemovedEvent event -> ScenarioRemovedEventAvro.newBuilder()
                    .setName(event.getName())
                    .build();
            default -> throw new IllegalStateException(
                    "Not allowed hub event type: " + hubEvent.getClass().getName()
            );
        };
    }

    private List<ScenarioConditionAvro> toListScenarioConditionAvro(List<ScenarioCondition> scenarioConditions) {
        return scenarioConditions.stream()
                .map(scenarioCondition -> ScenarioConditionAvro.newBuilder()
                        .setSensorId(scenarioCondition.getSensorId())
                        .setType(ConditionTypeAvro.valueOf(scenarioCondition.getType().name()))
                        .setOperation(ConditionOperationAvro.valueOf(scenarioCondition.getOperation().name()))
                        .setValue(scenarioCondition.getValue())
                        .build()
                )
                .toList();
    }

    private List<DeviceActionAvro> toListDeviceActionAvro(List<DeviceAction> deviceActions) {
        return deviceActions.stream()
                .map(deviceAction -> DeviceActionAvro.newBuilder()
                        .setSensorId(deviceAction.getSensorId())
                        .setType(ActionTypeAvro.valueOf(deviceAction.getType().name()))
                        .setValue(deviceAction.getValue())
                        .build()
                )
                .toList();
    }
}
