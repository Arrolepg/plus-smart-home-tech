package ru.yandex.practicum.analyzer.mapper;

import com.google.protobuf.Timestamp;
import lombok.experimental.UtilityClass;
import ru.yandex.practicum.analyzer.model.Scenario;
import ru.yandex.practicum.analyzer.model.ScenarioAction;
import ru.yandex.practicum.common.type.ActionType;
import ru.yandex.practicum.grpc.telemetry.event.ActionTypeProto;
import ru.yandex.practicum.grpc.telemetry.event.DeviceActionProto;
import ru.yandex.practicum.grpc.telemetry.event.DeviceActionRequest;

import java.time.Instant;

@UtilityClass
public class ActionRequestMapper {
    public DeviceActionRequest toDeviceActionRequest(Scenario scenario, ScenarioAction scenarioAction) {
        Instant now = Instant.now();

        return DeviceActionRequest.newBuilder()
                .setHubId(scenario.getHubId())
                .setScenarioName(scenario.getName())
                .setAction(toDeviceActionProto(scenarioAction))
                .setTimestamp(Timestamp.newBuilder()
                        .setSeconds(now.getEpochSecond())
                        .setNanos(now.getNano())
                        .build())
                .build();
    }

    private DeviceActionProto toDeviceActionProto(ScenarioAction scenarioAction) {
        return DeviceActionProto.newBuilder()
                .setSensorId(scenarioAction.getSensor().getId())
                .setActionType(toActionTypeProto(scenarioAction.getAction().getType()))
                .setValue(toValue(scenarioAction.getAction().getValue()))
                .build();
    }

    private ActionTypeProto toActionTypeProto(ActionType actionType) {
        return switch (actionType) {
            case ACTIVATE -> ActionTypeProto.ACTIVATE;
            case DEACTIVATE -> ActionTypeProto.DEACTIVATE;
            case INVERSE -> ActionTypeProto.INVERSE;
            case SET_VALUE -> ActionTypeProto.SET_VALUE;
        };
    }

    private int toValue(Integer value) {
        return value != null ? value : 0;
    }
}
