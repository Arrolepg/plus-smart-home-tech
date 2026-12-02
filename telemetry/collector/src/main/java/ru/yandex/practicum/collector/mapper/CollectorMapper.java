package ru.yandex.practicum.collector.mapper;

import com.google.protobuf.Timestamp;
import lombok.experimental.UtilityClass;
import ru.yandex.practicum.collector.dto.hub.abstrct.HubEvent;
import ru.yandex.practicum.collector.dto.hub.event.DeviceAddedEvent;
import ru.yandex.practicum.collector.dto.hub.event.DeviceRemovedEvent;
import ru.yandex.practicum.collector.dto.hub.event.ScenarioAddedEvent;
import ru.yandex.practicum.collector.dto.hub.event.ScenarioRemovedEvent;
import ru.yandex.practicum.collector.dto.hub.inner.DeviceAction;
import ru.yandex.practicum.collector.dto.hub.inner.ScenarioCondition;
import ru.yandex.practicum.collector.dto.hub.type.ActionType;
import ru.yandex.practicum.collector.dto.hub.type.ConditionOperation;
import ru.yandex.practicum.collector.dto.hub.type.ConditionType;
import ru.yandex.practicum.collector.dto.hub.type.DeviceType;
import ru.yandex.practicum.collector.dto.sensor.abstrct.SensorEvent;
import ru.yandex.practicum.collector.dto.sensor.event.*;
import ru.yandex.practicum.grpc.telemetry.event.*;
import ru.yandex.practicum.kafka.telemetry.event.*;

import java.time.Instant;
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

    public SensorEvent toSensorEvent(SensorEventProto sensorEventProto) {
        SensorEvent sensorEvent = switch (sensorEventProto.getPayloadCase()) {
            case CLIMATE_SENSOR -> toClimateSensorEvent(sensorEventProto);
            case LIGHT_SENSOR -> toLightSensorEvent(sensorEventProto);
            case MOTION_SENSOR -> toMotionSensorEvent(sensorEventProto);
            case SWITCH_SENSOR -> toSwitchSensorEvent(sensorEventProto);
            case TEMPERATURE_SENSOR -> toTemperatureSensorEvent(sensorEventProto);
            case PAYLOAD_NOT_SET -> throw new IllegalArgumentException(
                    "Sensor payload is not set for sensor with id = " + sensorEventProto.getId()
            );
        };

        sensorEvent.setId(sensorEventProto.getId());
        sensorEvent.setHubId(sensorEventProto.getHubId());
        sensorEvent.setTimestamp(toInstant(sensorEventProto.getTimestamp()));

        return sensorEvent;
    }

    public HubEvent toHubEvent(HubEventProto hubEventProto) {
        HubEvent hubEvent = switch (hubEventProto.getPayloadCase()) {
            case DEVICE_ADDED -> toDeviceAddedEvent(hubEventProto);
            case DEVICE_REMOVED -> toDeviceRemovedEvent(hubEventProto);
            case SCENARIO_ADDED -> toScenarioAddedEvent(hubEventProto);
            case SCENARIO_REMOVED -> toScenarioRemovedEvent(hubEventProto);
            case PAYLOAD_NOT_SET -> throw new IllegalArgumentException(
                    "Hub payload is not set for hub with id = " + hubEventProto.getHubId()
            );
        };

        hubEvent.setHubId(hubEventProto.getHubId());
        hubEvent.setTimestamp(toInstant(hubEventProto.getTimestamp()));

        return hubEvent;
    }

    private SensorEvent toClimateSensorEvent(SensorEventProto sensorEventProto) {
        ClimateSensorEvent climateSensorEvent = new ClimateSensorEvent();
        climateSensorEvent.setTemperatureC(sensorEventProto.getClimateSensor().getTemperatureC());
        climateSensorEvent.setHumidity(sensorEventProto.getClimateSensor().getHumidity());
        climateSensorEvent.setCo2Level(sensorEventProto.getClimateSensor().getCo2Level());

        return climateSensorEvent;
    }

    private SensorEvent toLightSensorEvent(SensorEventProto sensorEventProto) {
        LightSensorEvent lightSensorEvent = new LightSensorEvent();
        lightSensorEvent.setLinkQuality(sensorEventProto.getLightSensor().getLinkQuality());
        lightSensorEvent.setLuminosity(sensorEventProto.getLightSensor().getLuminosity());

        return lightSensorEvent;
    }

    private SensorEvent toMotionSensorEvent(SensorEventProto sensorEventProto) {
        MotionSensorEvent motionSensorEvent = new MotionSensorEvent();
        motionSensorEvent.setMotion(sensorEventProto.getMotionSensor().getMotion());
        motionSensorEvent.setVoltage(sensorEventProto.getMotionSensor().getVoltage());
        motionSensorEvent.setLinkQuality(sensorEventProto.getMotionSensor().getLinkQuality());

        return motionSensorEvent;
    }

    private SensorEvent toSwitchSensorEvent(SensorEventProto sensorEventProto) {
        SwitchSensorEvent switchSensorEvent = new SwitchSensorEvent();
        switchSensorEvent.setState(sensorEventProto.getSwitchSensor().getState());

        return switchSensorEvent;
    }

    private SensorEvent toTemperatureSensorEvent(SensorEventProto sensorEventProto) {
        TemperatureSensorEvent temperatureSensorEvent = new TemperatureSensorEvent();
        temperatureSensorEvent.setTemperatureC(sensorEventProto.getTemperatureSensor().getTemperatureC());
        temperatureSensorEvent.setTemperatureF(sensorEventProto.getTemperatureSensor().getTemperatureF());

        return temperatureSensorEvent;
    }

    private HubEvent toDeviceAddedEvent(HubEventProto hubEventProto) {
        DeviceAddedEvent deviceAddedEvent = new DeviceAddedEvent();
        deviceAddedEvent.setId(hubEventProto.getDeviceAdded().getId());
        deviceAddedEvent.setDeviceType(toDeviceType(hubEventProto.getDeviceAdded().getDeviceType()));

        return deviceAddedEvent;
    }

    private HubEvent toDeviceRemovedEvent(HubEventProto hubEventProto) {
        DeviceRemovedEvent deviceRemovedEvent = new DeviceRemovedEvent();
        deviceRemovedEvent.setId(hubEventProto.getDeviceRemoved().getId());

        return deviceRemovedEvent;
    }

    private HubEvent toScenarioAddedEvent(HubEventProto hubEventProto) {
        ScenarioAddedEvent scenarioAddedEvent = new ScenarioAddedEvent();
        scenarioAddedEvent.setName(hubEventProto.getScenarioAdded().getName());
        scenarioAddedEvent.setConditions(toListScenarioCondition(hubEventProto.getScenarioAdded().getConditionsList()));
        scenarioAddedEvent.setActions(toListDeviceAction(hubEventProto.getScenarioAdded().getActionsList()));

        return scenarioAddedEvent;
    }

    private HubEvent toScenarioRemovedEvent(HubEventProto hubEventProto) {
        ScenarioRemovedEvent scenarioRemovedEvent = new ScenarioRemovedEvent();
        scenarioRemovedEvent.setName(hubEventProto.getScenarioRemoved().getName());

        return scenarioRemovedEvent;
    }

    private DeviceType toDeviceType(DeviceTypeProto deviceTypeProto) {
        return switch (deviceTypeProto) {
            case CLIMATE_SENSOR -> DeviceType.CLIMATE_SENSOR;
            case LIGHT_SENSOR -> DeviceType.LIGHT_SENSOR;
            case MOTION_SENSOR -> DeviceType.MOTION_SENSOR;
            case SWITCH_SENSOR -> DeviceType.SWITCH_SENSOR;
            case TEMPERATURE_SENSOR -> DeviceType.TEMPERATURE_SENSOR;
            case UNRECOGNIZED -> throw new IllegalArgumentException(
                    "Unknown device type: " + deviceTypeProto
            );
        };
    }

    private List<ScenarioCondition> toListScenarioCondition(List<ScenarioConditionProto> scenarioConditionsProto) {
        return scenarioConditionsProto.stream()
                .map(CollectorMapper::toScenarioCondition)
                .toList();
    }

    private List<DeviceAction> toListDeviceAction(List<DeviceActionProto> deviceActionsProto) {
        return deviceActionsProto.stream()
                .map(CollectorMapper::toDeviceAction)
                .toList();
    }

    private ScenarioCondition toScenarioCondition(ScenarioConditionProto scenarioConditionProto) {
        ScenarioCondition scenarioCondition = new ScenarioCondition();
        scenarioCondition.setSensorId(scenarioConditionProto.getSensorId());
        scenarioCondition.setValue(toScenarioConditionValue(scenarioConditionProto));
        scenarioCondition.setOperation(toConditionOperation(scenarioConditionProto.getConditionOperation()));
        scenarioCondition.setType(toConditionType(scenarioConditionProto.getConditionType()));

        return scenarioCondition;

    }

    private Object toScenarioConditionValue(ScenarioConditionProto scenarioConditionProto) {
        return switch (scenarioConditionProto.getValueCase()) {
            case INT_VALUE -> scenarioConditionProto.getIntValue();
            case BOOL_VALUE -> scenarioConditionProto.getBoolValue();
            case VALUE_NOT_SET -> null;
        };
    }

    private ConditionOperation toConditionOperation(ConditionOperationProto conditionOperationProto) {
        return switch (conditionOperationProto) {
            case EQUALS -> ConditionOperation.EQUALS;
            case LOWER_THAN -> ConditionOperation.LOWER_THAN;
            case GREATER_THAN -> ConditionOperation.GREATER_THAN;
            case UNRECOGNIZED -> throw new IllegalArgumentException(
                    "Unknown condition operation: " + conditionOperationProto
            );
        };
    }

    private ConditionType toConditionType(ConditionTypeProto conditionTypeProto) {
        return switch (conditionTypeProto) {
            case MOTION -> ConditionType.MOTION;
            case SWITCH -> ConditionType.SWITCH;
            case HUMIDITY -> ConditionType.HUMIDITY;
            case LUMINOSITY -> ConditionType.LUMINOSITY;
            case TEMPERATURE -> ConditionType.TEMPERATURE;
            case CO2LEVEL -> ConditionType.CO2LEVEL;
            case UNRECOGNIZED -> throw new IllegalArgumentException(
                    "Unknown condition type: " + conditionTypeProto
            );
        };
    }

    private DeviceAction toDeviceAction(DeviceActionProto deviceActionProto) {
        DeviceAction deviceAction = new DeviceAction();
        deviceAction.setSensorId(deviceActionProto.getSensorId());
        deviceAction.setValue(deviceActionProto.getValue());
        deviceAction.setType(toActionType(deviceActionProto.getActionType()));

        return deviceAction;
    }

    private ActionType toActionType(ActionTypeProto actionTypeProto) {
        return switch (actionTypeProto) {
            case INVERSE -> ActionType.INVERSE;
            case ACTIVATE -> ActionType.ACTIVATE;
            case DEACTIVATE -> ActionType.DEACTIVATE;
            case SET_VALUE -> ActionType.SET_VALUE;
            case UNRECOGNIZED -> throw new IllegalArgumentException(
                    "Unknown action type: " + actionTypeProto
            );
        };
    }

    private Instant toInstant(Timestamp timestamp) {
        return Instant.ofEpochSecond(timestamp.getSeconds(), timestamp.getNanos());
    }
}
