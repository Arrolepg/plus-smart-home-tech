package ru.yandex.practicum.analyzer.mapper;

import lombok.experimental.UtilityClass;
import ru.yandex.practicum.analyzer.model.*;
import ru.yandex.practicum.analyzer.model.embeddable.ScenarioActionId;
import ru.yandex.practicum.analyzer.model.embeddable.ScenarioConditionId;
import ru.yandex.practicum.common.type.ActionType;
import ru.yandex.practicum.common.type.ConditionOperation;
import ru.yandex.practicum.common.type.ConditionType;
import ru.yandex.practicum.kafka.telemetry.event.*;

@UtilityClass
public class HubEventMapper {
    public Sensor toSensor(DeviceAddedEventAvro deviceAddedEventAvro, String hubId) {
        return Sensor.builder()
                .id(deviceAddedEventAvro.getId())
                .hubId(hubId)
                .build();
    }

    public Condition toCondition(ScenarioConditionAvro scenarioConditionAvro) {
        return Condition.builder()
                .type(toConditionType(scenarioConditionAvro.getType()))
                .operation(toConditionOperation(scenarioConditionAvro.getOperation()))
                .value(extractIntValue(scenarioConditionAvro.getValue()))
                .build();
    }

    public Action toAction(DeviceActionAvro deviceActionAvro) {
        return Action.builder()
                .type(toActionType(deviceActionAvro.getType()))
                .value(deviceActionAvro.getValue())
                .build();
    }

    public Scenario toScenario(String hubId, String name) {
        return Scenario.builder()
                .hubId(hubId)
                .name(name)
                .build();
    }

    public ScenarioCondition toScenarioCondition(Scenario scenario, Sensor sensor, Condition condition) {
        return ScenarioCondition.builder()
                .id(ScenarioConditionId.builder()
                        .scenarioId(scenario.getId())
                        .sensorId(sensor.getId())
                        .conditionId(condition.getId())
                        .build())
                .scenario(scenario)
                .sensor(sensor)
                .condition(condition)
                .build();
    }

    public ScenarioAction toScenarioAction(Scenario scenario, Sensor sensor, Action action) {
        return ScenarioAction.builder()
                .id(ScenarioActionId.builder()
                        .scenarioId(scenario.getId())
                        .sensorId(sensor.getId())
                        .actionId(action.getId())
                        .build())
                .scenario(scenario)
                .sensor(sensor)
                .action(action)
                .build();
    }

    private ConditionType toConditionType(ConditionTypeAvro conditionTypeAvro) {
        return switch (conditionTypeAvro) {
            case MOTION -> ConditionType.MOTION;
            case LUMINOSITY -> ConditionType.LUMINOSITY;
            case SWITCH -> ConditionType.SWITCH;
            case TEMPERATURE -> ConditionType.TEMPERATURE;
            case HUMIDITY -> ConditionType.HUMIDITY;
            case CO2LEVEL -> ConditionType.CO2LEVEL;
        };
    }

    private ConditionOperation toConditionOperation(ConditionOperationAvro conditionOperationAvro) {
        return switch (conditionOperationAvro) {
            case EQUALS -> ConditionOperation.EQUALS;
            case GREATER_THAN -> ConditionOperation.GREATER_THAN;
            case LOWER_THAN -> ConditionOperation.LOWER_THAN;
        };
    }

    private Integer extractIntValue(Object value) {
        if (value instanceof Integer i) return i;
        if (value instanceof Boolean b) return b ? 1 : 0;

        return null;
    }

    private ActionType toActionType(ActionTypeAvro actionTypeAvro) {
        return switch (actionTypeAvro) {
            case DEACTIVATE -> ActionType.DEACTIVATE;
            case ACTIVATE -> ActionType.ACTIVATE;
            case INVERSE -> ActionType.INVERSE;
            case SET_VALUE -> ActionType.SET_VALUE;
        };
    }
}
