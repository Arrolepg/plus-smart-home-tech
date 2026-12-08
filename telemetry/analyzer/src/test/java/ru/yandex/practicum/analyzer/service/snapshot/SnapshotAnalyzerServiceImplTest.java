package ru.yandex.practicum.analyzer.service.snapshot;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.analyzer.client.HubRouterClient;
import ru.yandex.practicum.analyzer.model.*;
import ru.yandex.practicum.analyzer.repository.ScenarioRepository;
import ru.yandex.practicum.common.type.ActionType;
import ru.yandex.practicum.common.type.ConditionOperation;
import ru.yandex.practicum.common.type.ConditionType;
import ru.yandex.practicum.grpc.telemetry.event.DeviceActionRequest;
import ru.yandex.practicum.kafka.telemetry.event.SensorSnapshotAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorStateAvro;
import ru.yandex.practicum.kafka.telemetry.event.TemperatureSensorEventAvro;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SnapshotAnalyzerServiceImplTest {
    private static final String HUB_ID = "hub-1";
    private static final String SENSOR_ID = "sensor-1";
    private static final String SCENARIO_NAME = "test-scenario";

    @Mock
    private ScenarioRepository scenarioRepository;

    @Mock
    private HubRouterClient hubRouterClient;

    @InjectMocks
    private SnapshotAnalyzerServiceImpl analyzerService;

    @Test
    void testAnalyzeSendsActionWhenConditionsMatch() {
        Scenario scenario = createScenario(ConditionOperation.LOWER_THAN);
        SensorSnapshotAvro snapshot = createSnapshot();
        when(scenarioRepository.findByHubId(HUB_ID)).thenReturn(List.of(scenario));

        analyzerService.analyze(snapshot);
        verify(hubRouterClient, times(1)).sendDeviceAction(any(DeviceActionRequest.class));
    }

    @Test
    void testAnalyzeDoesNotSendActionWhenConditionsNotMatch() {
        Scenario scenario = createScenario(ConditionOperation.GREATER_THAN);
        SensorSnapshotAvro snapshot = createSnapshot();
        when(scenarioRepository.findByHubId(HUB_ID)).thenReturn(List.of(scenario));

        analyzerService.analyze(snapshot);
        verifyNoInteractions(hubRouterClient);
    }

    private Scenario createScenario(ConditionOperation op) {
        Sensor sensor = Sensor.builder()
                .id(SENSOR_ID)
                .hubId(HUB_ID)
                .build();

        Condition condition = Condition.builder()
                .type(ConditionType.TEMPERATURE)
                .value(15)
                .operation(op)
                .build();

        ScenarioCondition scenarioCondition = ScenarioCondition.builder()
                .sensor(sensor)
                .condition(condition)
                .build();

        Action action = Action.builder()
                .type(ActionType.ACTIVATE)
                .build();

        ScenarioAction scenarioAction = ScenarioAction.builder()
                .sensor(sensor)
                .action(action)
                .build();

        return Scenario.builder()
                .name(SCENARIO_NAME)
                .hubId(HUB_ID)
                .conditions(List.of(scenarioCondition))
                .actions(List.of(scenarioAction))
                .build();
    }

    private SensorSnapshotAvro createSnapshot() {
        SensorStateAvro state = SensorStateAvro.newBuilder()
                .setTimestamp(Instant.now())
                .setData(TemperatureSensorEventAvro.newBuilder()
                        .setTemperatureC(10)
                        .setTemperatureF(40)
                        .build())
                .build();

        return SensorSnapshotAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(Instant.now())
                .setSensorState(Map.of(SENSOR_ID, state))
                .build();
    }
}
