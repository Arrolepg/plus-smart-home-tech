package ru.yandex.practicum.analyzer;

import org.junit.jupiter.api.Test;
import ru.yandex.practicum.grpc.telemetry.event.DeviceActionRequest;
import ru.yandex.practicum.kafka.telemetry.event.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

public class AnalyzerIntegrationTest extends AbstractIntegrationTest {
    private static final String HUBS_TOPIC = "telemetry.hubs.v1";
    private static final String SNAPSHOT_TOPIC = "telemetry.snapshots.v1";
    private static final String SCENARIO_NAME_2 = "test-scenario-2";

    @Test
    void testFullPipeline() {
        DeviceAddedEventAvro sensor1 = DeviceAddedEventAvro.newBuilder()
                .setId(SENSOR_ID)
                .setType(DeviceTypeAvro.TEMPERATURE_SENSOR)
                .build();
        HubEventAvro hubEvent1 = HubEventAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(Instant.now())
                .setPayload(sensor1)
                .build();
        kafkaTemplate.send(HUBS_TOPIC, HUB_ID, hubEvent1);

        await().until(
                () -> sensorRepository.existsById(SENSOR_ID)
        );

        DeviceAddedEventAvro sensor2 = DeviceAddedEventAvro.newBuilder()
                .setId(ACTION_SENSOR_ID)
                .setType(DeviceTypeAvro.SWITCH_SENSOR)
                .build();
        HubEventAvro hubEvent2 = HubEventAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(Instant.now())
                .setPayload(sensor2)
                .build();
        kafkaTemplate.send(HUBS_TOPIC, HUB_ID, hubEvent2);

        await().until(
                () -> sensorRepository.existsById(ACTION_SENSOR_ID)
        );

        ScenarioConditionAvro cond = ScenarioConditionAvro.newBuilder()
                .setSensorId(SENSOR_ID)
                .setType(ConditionTypeAvro.TEMPERATURE)
                .setOperation(ConditionOperationAvro.LOWER_THAN)
                .setValue(10)
                .build();
        DeviceActionAvro action = DeviceActionAvro.newBuilder()
                .setSensorId(ACTION_SENSOR_ID)
                .setType(ActionTypeAvro.ACTIVATE)
                .build();
        ScenarioAddedEventAvro scenario = ScenarioAddedEventAvro.newBuilder()
                .setName(SCENARIO_NAME)
                .setConditions(List.of(cond))
                .setActions(List.of(action))
                .build();
        HubEventAvro scenarioEvent = HubEventAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(Instant.now())
                .setPayload(scenario)
                .build();
        kafkaTemplate.send(HUBS_TOPIC, HUB_ID, scenarioEvent);

        await().until(
                () -> scenarioRepository.findByHubIdAndName(HUB_ID, SCENARIO_NAME)
                        .isPresent()
        );

        ScenarioConditionAvro cond2 = ScenarioConditionAvro.newBuilder()
                .setSensorId(SENSOR_ID)
                .setType(ConditionTypeAvro.TEMPERATURE)
                .setOperation(ConditionOperationAvro.LOWER_THAN)
                .setValue(20)
                .build();
        DeviceActionAvro action2 = DeviceActionAvro.newBuilder()
                .setSensorId(ACTION_SENSOR_ID)
                .setType(ActionTypeAvro.DEACTIVATE)
                .build();
        ScenarioAddedEventAvro scenario2 = ScenarioAddedEventAvro.newBuilder()
                .setName(SCENARIO_NAME_2)
                .setConditions(List.of(cond2))
                .setActions(List.of(action2))
                .build();
        HubEventAvro scenarioEvent2 = HubEventAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(Instant.now())
                .setPayload(scenario2)
                .build();
        kafkaTemplate.send(HUBS_TOPIC, HUB_ID, scenarioEvent2);

        await().until(
                () -> scenarioRepository.findByHubIdAndName(HUB_ID, SCENARIO_NAME_2)
                        .isPresent()
        );

        SensorStateAvro state = SensorStateAvro.newBuilder()
                .setTimestamp(Instant.now())
                .setData(TemperatureSensorEventAvro.newBuilder()
                        .setTemperatureC(5)
                        .setTemperatureF(41)
                        .build())
                .build();
        SensorSnapshotAvro snapshot = SensorSnapshotAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(Instant.now())
                .setSensorState(Map.of(SENSOR_ID, state))
                .build();
        kafkaTemplate.send(SNAPSHOT_TOPIC, HUB_ID, snapshot);

        await().untilAsserted(
                () -> verify(hubRouterClient, org.mockito.Mockito.atLeastOnce())
                        .sendDeviceAction(any(DeviceActionRequest.class))
        );
    }
}