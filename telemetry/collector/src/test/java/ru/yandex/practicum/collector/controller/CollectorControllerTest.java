package ru.yandex.practicum.collector.controller;

import com.google.protobuf.Empty;
import com.google.protobuf.Timestamp;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import ru.yandex.practicum.collector.kafka.producer.KafkaEventProducer;
import ru.yandex.practicum.grpc.telemetry.collector.CollectorControllerGrpc;
import ru.yandex.practicum.grpc.telemetry.event.*;
import ru.yandex.practicum.kafka.telemetry.event.*;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test-grpc")
class CollectorControllerTest {
    private static final String HUB_ID = "hub-1";
    private static final String SENSOR_ID = "sensor-1";
    private static final String DEVICE_ID = "device-1";
    private static final String SCENARIO_NAME = "Autolight";
    private static final Instant TS = Instant.parse("2026-11-22T10:00:00.123Z");

    @GrpcClient("collector")
    private CollectorControllerGrpc.CollectorControllerBlockingStub stub;

    @MockBean
    private KafkaEventProducer kafkaEventProducer;

    @Test
    void testCollectSensorEventSendsClimateAvroToKafka() {
        SensorEventProto request = SensorEventProto.newBuilder()
                .setId(SENSOR_ID)
                .setHubId(HUB_ID)
                .setTimestamp(toTimestamp())
                .setClimateSensor(ClimateSensorProto.newBuilder()
                        .setTemperatureC(22)
                        .setHumidity(55)
                        .setCo2Level(800))
                .build();

        Empty response = stub.collectSensorEvent(request);
        assertThat(response).isEqualTo(Empty.getDefaultInstance());

        SensorEventAvro avro = captureSensorAvro();
        assertThat(avro.getId()).isEqualTo(SENSOR_ID);
        assertThat(avro.getHubId()).isEqualTo(HUB_ID);
        assertThat(avro.getTimestamp()).isEqualTo(TS);
        assertThat(avro.getPayload()).isInstanceOf(ClimateSensorEventAvro.class);

        ClimateSensorEventAvro payload = (ClimateSensorEventAvro) avro.getPayload();
        assertThat(payload.getTemperatureC()).isEqualTo(22);
        assertThat(payload.getHumidity()).isEqualTo(55);
        assertThat(payload.getCo2Level()).isEqualTo(800);
    }

    @Test
    void testCollectSensorEventSendsLightAvroToKafka() {
        SensorEventProto request = SensorEventProto.newBuilder()
                .setId(SENSOR_ID).setHubId(HUB_ID).setTimestamp(toTimestamp())
                .setLightSensor(LightSensorProto.newBuilder()
                        .setLinkQuality(80)
                        .setLuminosity(500))
                .build();

        stub.collectSensorEvent(request);

        SensorEventAvro avro = captureSensorAvro();
        assertThat(avro.getPayload()).isInstanceOf(LightSensorEventAvro.class);
        LightSensorEventAvro payload = (LightSensorEventAvro) avro.getPayload();
        assertThat(payload.getLinkQuality()).isEqualTo(80);
        assertThat(payload.getLuminosity()).isEqualTo(500);
    }

    @Test
    void testCollectSensorEventSendsMotionAvroToKafka() {
        SensorEventProto request = SensorEventProto.newBuilder()
                .setId(SENSOR_ID).setHubId(HUB_ID).setTimestamp(toTimestamp())
                .setMotionSensor(MotionSensorProto.newBuilder()
                        .setLinkQuality(90)
                        .setMotion(true)
                        .setVoltage(100))
                .build();

        stub.collectSensorEvent(request);

        SensorEventAvro avro = captureSensorAvro();
        assertThat(avro.getPayload()).isInstanceOf(MotionSensorEventAvro.class);
        MotionSensorEventAvro payload = (MotionSensorEventAvro) avro.getPayload();
        assertThat(payload.getLinkQuality()).isEqualTo(90);
        assertThat(payload.getMotion()).isTrue();
        assertThat(payload.getVoltage()).isEqualTo(100);
    }

    @Test
    void testCollectSensorEventSendsSwitchAvroToKafka() {
        SensorEventProto request = SensorEventProto.newBuilder()
                .setId(SENSOR_ID).setHubId(HUB_ID).setTimestamp(toTimestamp())
                .setSwitchSensor(SwitchSensorProto.newBuilder().setState(true))
                .build();

        stub.collectSensorEvent(request);

        SensorEventAvro avro = captureSensorAvro();
        assertThat(avro.getPayload()).isInstanceOf(SwitchSensorEventAvro.class);
        assertThat(((SwitchSensorEventAvro) avro.getPayload()).getState()).isTrue();
    }

    @Test
    void testCollectSensorEventSendsTemperatureAvroToKafka() {
        SensorEventProto request = SensorEventProto.newBuilder()
                .setId(SENSOR_ID).setHubId(HUB_ID).setTimestamp(toTimestamp())
                .setTemperatureSensor(TemperatureSensorProto.newBuilder()
                        .setTemperatureC(20)
                        .setTemperatureF(68))
                .build();

        stub.collectSensorEvent(request);

        SensorEventAvro avro = captureSensorAvro();
        assertThat(avro.getPayload()).isInstanceOf(TemperatureSensorEventAvro.class);
        TemperatureSensorEventAvro payload = (TemperatureSensorEventAvro) avro.getPayload();
        assertThat(payload.getTemperatureC()).isEqualTo(20);
        assertThat(payload.getTemperatureF()).isEqualTo(68);
    }

    @Test
    void testCollectSensorEventInvalidArgument() {
        SensorEventProto request = SensorEventProto.newBuilder()
                .setId(SENSOR_ID).setHubId(HUB_ID).setTimestamp(toTimestamp())
                .build();

        assertThatThrownBy(() -> stub.collectSensorEvent(request))
                .isInstanceOf(StatusRuntimeException.class)
                .satisfies(ex -> {
                    StatusRuntimeException grpcEx = (StatusRuntimeException) ex;
                    assertThat(grpcEx.getStatus().getCode())
                            .isEqualTo(Status.Code.INVALID_ARGUMENT);
                    assertThat(grpcEx.getStatus().getDescription())
                            .contains("No handler found for sensor with payload: PAYLOAD_NOT_SET");
                });

        verifyNoInteractions(kafkaEventProducer);
    }

    @Test
    void testCollectSensorEventInvalidArgumentWithFieldPath() {
        SensorEventProto request = SensorEventProto.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(toTimestamp())
                .setSwitchSensor(SwitchSensorProto.newBuilder().setState(true))
                .build();

        assertThatThrownBy(() -> stub.collectSensorEvent(request))
                .isInstanceOf(StatusRuntimeException.class)
                .satisfies(ex -> {
                    StatusRuntimeException grpcEx = (StatusRuntimeException) ex;
                    assertThat(grpcEx.getStatus().getCode())
                            .isEqualTo(Status.Code.INVALID_ARGUMENT);
                    assertThat(grpcEx.getStatus().getDescription())
                            .contains("id")
                            .contains("must be specified");
                });

        verifyNoInteractions(kafkaEventProducer);
    }

    @Test
    void testCollectHubEventSendsDeviceAddedAvroToKafka() {
        HubEventProto request = HubEventProto.newBuilder()
                .setHubId(HUB_ID).setTimestamp(toTimestamp())
                .setDeviceAdded(DeviceAddedEventProto.newBuilder()
                        .setId(DEVICE_ID)
                        .setDeviceType(DeviceTypeProto.MOTION_SENSOR))
                .build();

        stub.collectHubEvent(request);

        HubEventAvro avro = captureHubAvro();
        assertThat(avro.getHubId()).isEqualTo(HUB_ID);
        assertThat(avro.getTimestamp()).isEqualTo(TS);
        assertThat(avro.getPayload()).isInstanceOf(DeviceAddedEventAvro.class);
        DeviceAddedEventAvro payload = (DeviceAddedEventAvro) avro.getPayload();
        assertThat(payload.getId()).isEqualTo(DEVICE_ID);
        assertThat(payload.getType()).isEqualTo(DeviceTypeAvro.MOTION_SENSOR);
    }

    @Test
    void testCollectHubEventSendsDeviceRemovedAvroToKafka() {
        HubEventProto request = HubEventProto.newBuilder()
                .setHubId(HUB_ID).setTimestamp(toTimestamp())
                .setDeviceRemoved(DeviceRemovedEventProto.newBuilder().setId(DEVICE_ID))
                .build();

        stub.collectHubEvent(request);

        HubEventAvro avro = captureHubAvro();
        assertThat(avro.getPayload()).isInstanceOf(DeviceRemovedEventAvro.class);
        assertThat(((DeviceRemovedEventAvro) avro.getPayload()).getId()).isEqualTo(DEVICE_ID);
    }

    @Test
    void testCollectHubEventSendsScenarioAddedAvroToKafka() {
        ScenarioConditionProto condition = ScenarioConditionProto.newBuilder()
                .setSensorId(SENSOR_ID)
                .setConditionType(ConditionTypeProto.MOTION)
                .setConditionOperation(ConditionOperationProto.EQUALS)
                .setIntValue(1)
                .build();
        DeviceActionProto action = DeviceActionProto.newBuilder()
                .setSensorId("sensor-2")
                .setActionType(ActionTypeProto.ACTIVATE)
                .setValue(1)
                .build();

        HubEventProto request = HubEventProto.newBuilder()
                .setHubId(HUB_ID).setTimestamp(toTimestamp())
                .setScenarioAdded(ScenarioAddedEventProto.newBuilder()
                        .setName(SCENARIO_NAME)
                        .addConditions(condition)
                        .addActions(action))
                .build();

        stub.collectHubEvent(request);

        HubEventAvro avro = captureHubAvro();
        assertThat(avro.getPayload()).isInstanceOf(ScenarioAddedEventAvro.class);
        ScenarioAddedEventAvro payload = (ScenarioAddedEventAvro) avro.getPayload();
        assertThat(payload.getName()).isEqualTo(SCENARIO_NAME);
        assertThat(payload.getConditions()).hasSize(1);
        assertThat(payload.getActions()).hasSize(1);
        assertThat(payload.getConditions().getFirst().getSensorId()).isEqualTo(SENSOR_ID);
        assertThat(payload.getActions().getFirst().getSensorId()).isEqualTo("sensor-2");
    }

    @Test
    void testCollectHubEventSendsScenarioRemovedAvroToKafka() {
        HubEventProto request = HubEventProto.newBuilder()
                .setHubId(HUB_ID).setTimestamp(toTimestamp())
                .setScenarioRemoved(ScenarioRemovedEventProto.newBuilder().setName(SCENARIO_NAME))
                .build();

        stub.collectHubEvent(request);

        HubEventAvro avro = captureHubAvro();
        assertThat(avro.getPayload()).isInstanceOf(ScenarioRemovedEventAvro.class);
        assertThat(((ScenarioRemovedEventAvro) avro.getPayload()).getName())
                .isEqualTo(SCENARIO_NAME);
    }

    @Test
    void testCollectHubEventInvalidArgument() {
        HubEventProto request = HubEventProto.newBuilder()
                .setHubId(HUB_ID).setTimestamp(toTimestamp())
                .build();

        assertThatThrownBy(() -> stub.collectHubEvent(request))
                .isInstanceOf(StatusRuntimeException.class)
                .satisfies(ex -> {
                    StatusRuntimeException grpcEx = (StatusRuntimeException) ex;
                    assertThat(grpcEx.getStatus().getCode())
                            .isEqualTo(Status.Code.INVALID_ARGUMENT);
                    assertThat(grpcEx.getStatus().getDescription())
                            .contains("No handler found for hub with payload: PAYLOAD_NOT_SET");
                });

        verifyNoInteractions(kafkaEventProducer);
    }

    @Test
    void testCollectHubEventWithBlankHubIdInvalidArgument() {
        HubEventProto request = HubEventProto.newBuilder()
                .setTimestamp(toTimestamp())
                .setDeviceRemoved(DeviceRemovedEventProto.newBuilder().setId(DEVICE_ID))
                .build();

        assertThatThrownBy(() -> stub.collectHubEvent(request))
                .isInstanceOf(StatusRuntimeException.class)
                .satisfies(ex -> {
                    StatusRuntimeException grpcEx = (StatusRuntimeException) ex;
                    assertThat(grpcEx.getStatus().getCode())
                            .isEqualTo(Status.Code.INVALID_ARGUMENT);
                    assertThat(grpcEx.getStatus().getDescription())
                            .contains("hubId")
                            .contains("must be specified");
                });

        verifyNoInteractions(kafkaEventProducer);
    }

    @Test
    void testCollectHubEventWithShortScenarioNameInvalidArgument() {
        HubEventProto request = HubEventProto.newBuilder()
                .setHubId(HUB_ID).setTimestamp(toTimestamp())
                .setScenarioAdded(ScenarioAddedEventProto.newBuilder()
                        .setName("ab")
                        .addConditions(ScenarioConditionProto.newBuilder()
                                .setSensorId("sensor-1")
                                .setConditionType(ConditionTypeProto.MOTION)
                                .setConditionOperation(ConditionOperationProto.EQUALS)
                                .setIntValue(1))
                        .addActions(DeviceActionProto.newBuilder()
                                .setSensorId("sensor-2")
                                .setActionType(ActionTypeProto.ACTIVATE)
                                .setValue(1)))
                .build();

        assertThatThrownBy(() -> stub.collectHubEvent(request))
                .isInstanceOf(StatusRuntimeException.class)
                .satisfies(ex -> {
                    StatusRuntimeException grpcEx = (StatusRuntimeException) ex;
                    assertThat(grpcEx.getStatus().getCode())
                            .isEqualTo(Status.Code.INVALID_ARGUMENT);
                    assertThat(grpcEx.getStatus().getDescription())
                            .contains("name")
                            .contains("Min length of name field - 3 symbols");
                });

        verifyNoInteractions(kafkaEventProducer);
    }

    private static Timestamp toTimestamp() {
        return Timestamp.newBuilder()
                .setSeconds(TS.getEpochSecond())
                .setNanos(TS.getNano())
                .build();
    }

    private SensorEventAvro captureSensorAvro() {
        ArgumentCaptor<SensorEventAvro> captor =
                ArgumentCaptor.forClass(SensorEventAvro.class);
        verify(kafkaEventProducer).sendSensorEvent(
                eq(HUB_ID), eq(TS), captor.capture());
        verify(kafkaEventProducer, never()).sendHubEvent(any(), any(), any());
        return captor.getValue();
    }

    private HubEventAvro captureHubAvro() {
        ArgumentCaptor<HubEventAvro> captor =
                ArgumentCaptor.forClass(HubEventAvro.class);
        verify(kafkaEventProducer).sendHubEvent(
                eq(HUB_ID), eq(TS), captor.capture());
        verify(kafkaEventProducer, never()).sendSensorEvent(any(), any(), any());
        return captor.getValue();
    }
}