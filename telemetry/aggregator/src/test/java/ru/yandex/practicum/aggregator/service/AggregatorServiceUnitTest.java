package ru.yandex.practicum.aggregator.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.kafka.telemetry.event.MotionSensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorSnapshotAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorStateAvro;
import ru.yandex.practicum.kafka.telemetry.event.SwitchSensorEventAvro;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

@ExtendWith(MockitoExtension.class)
public class AggregatorServiceUnitTest {
    private static final String HUB_ID = "hub-1";
    private static final String OTHER_HUB_ID = "hub-2";
    private static final String SENSOR_ID = "sensor-1";
    private static final String OTHER_SENSOR_ID = "sensor-2";
    private static final Instant TIMESTAMP = Instant.parse("2026-11-22T10:00:00.000Z");
    private static final Instant OLD_TIMESTAMP = Instant.parse("2026-11-22T09:59:59.000Z");
    private static final Instant NEW_TIMESTAMP = Instant.parse("2026-11-22T10:00:01.000Z");

    @InjectMocks
    private AggregatorServiceImpl aggregatorService;

    @Test
    void testUpdateStateWithNewHub() {
        SensorEventAvro event = createMotionSensorEvent();

        Optional<SensorSnapshotAvro> result = aggregatorService.updateState(event);

        assertThat(result).isPresent();
        SensorSnapshotAvro snapshot = result.get();
        SensorStateAvro state = snapshot.getSensorState().get(SENSOR_ID);
        assertAll(
                () -> assertThat(snapshot.getHubId()).isEqualTo(HUB_ID),
                () -> assertThat(snapshot.getTimestamp()).isEqualTo(TIMESTAMP),
                () -> assertThat(snapshot.getSensorState()).hasSize(1),
                () -> assertThat(state.getTimestamp()).isEqualTo(TIMESTAMP),
                () -> assertThat(state.getData()).isEqualTo(event.getPayload())
        );
    }

    @Test
    void testUpdateStateWithNewSensorForExistingHub() {
        SensorSnapshotAvro first = aggregatorService.updateState(createMotionSensorEvent()).orElseThrow();

        Optional<SensorSnapshotAvro> result = aggregatorService
                .updateState(createSensorEvent(OTHER_SENSOR_ID, NEW_TIMESTAMP, createSwitchPayload(true)));

        assertThat(result).isPresent();
        SensorSnapshotAvro snapshot = result.get();
        assertAll(
                () -> assertThat(snapshot).isSameAs(first),
                () -> assertThat(snapshot.getTimestamp()).isEqualTo(NEW_TIMESTAMP),
                () -> assertThat(snapshot.getSensorState()).hasSize(2),
                () -> assertThat(snapshot.getSensorState()).containsKeys(SENSOR_ID, OTHER_SENSOR_ID)
        );
    }

    @Test
    void testUpdateStateWithChangedPayload() {
        aggregatorService.updateState(createMotionSensorEvent());

        Optional<SensorSnapshotAvro> result = aggregatorService
                .updateState(createSensorEvent(SENSOR_ID, NEW_TIMESTAMP, createMotionPayload(false)));

        assertThat(result).isPresent();
        SensorSnapshotAvro snapshot = result.get();
        SensorStateAvro state = snapshot.getSensorState().get(SENSOR_ID);
        assertAll(
                () -> assertThat(snapshot.getTimestamp()).isEqualTo(NEW_TIMESTAMP),
                () -> assertThat(snapshot.getSensorState()).hasSize(1),
                () -> assertThat(state.getTimestamp()).isEqualTo(NEW_TIMESTAMP),
                () -> assertThat(((MotionSensorEventAvro) state.getData()).getMotion()).isFalse()
        );
    }

    @Test
    void testUpdateStateWithChangedPayloadType() {
        aggregatorService.updateState(createMotionSensorEvent());

        Optional<SensorSnapshotAvro> result = aggregatorService
                .updateState(createSensorEvent(SENSOR_ID, NEW_TIMESTAMP, createSwitchPayload(false)));

        assertThat(result).isPresent();
        SensorStateAvro state = result.get().getSensorState().get(SENSOR_ID);
        assertAll(
                () -> assertThat(state.getData()).isInstanceOf(SwitchSensorEventAvro.class),
                () -> assertThat(((SwitchSensorEventAvro) state.getData()).getState()).isFalse()
        );
    }

    @Test
    void testUpdateStateWithSamePayload() {
        SensorSnapshotAvro snapshot = aggregatorService.updateState(createMotionSensorEvent()).orElseThrow();

        Optional<SensorSnapshotAvro> result = aggregatorService
                .updateState(createSensorEvent(SENSOR_ID, NEW_TIMESTAMP, createMotionPayload(true)));

        assertAll(
                () -> assertThat(result).isEmpty(),
                () -> assertThat(snapshot.getTimestamp()).isEqualTo(TIMESTAMP),
                () -> assertThat(snapshot.getSensorState().get(SENSOR_ID).getTimestamp()).isEqualTo(TIMESTAMP)
        );
    }

    @Test
    void testUpdateStateWithOlderEvent() {
        SensorSnapshotAvro snapshot = aggregatorService.updateState(createMotionSensorEvent()).orElseThrow();

        Optional<SensorSnapshotAvro> result = aggregatorService
                .updateState(createSensorEvent(SENSOR_ID, OLD_TIMESTAMP, createSwitchPayload(true)));

        assertAll(
                () -> assertThat(result).isEmpty(),
                () -> assertThat(snapshot.getTimestamp()).isEqualTo(TIMESTAMP),
                () -> assertThat(snapshot.getSensorState().get(SENSOR_ID).getData())
                        .isInstanceOf(MotionSensorEventAvro.class)
        );
    }

    @Test
    void testUpdateStateWithSameTimestampAndChangedPayload() {
        aggregatorService.updateState(createMotionSensorEvent());

        Optional<SensorSnapshotAvro> result = aggregatorService
                .updateState(createSensorEvent(SENSOR_ID, TIMESTAMP, createMotionPayload(false)));

        assertThat(result).isPresent();
        assertAll(
                () -> assertThat(result.get().getTimestamp()).isEqualTo(TIMESTAMP),
                () -> assertThat(result.get().getSensorState().get(SENSOR_ID).getData())
                        .isEqualTo(createMotionPayload(false))
        );
    }

    @Test
    void testUpdateStateWithDifferentHubs() {
        SensorSnapshotAvro first = aggregatorService.updateState(createMotionSensorEvent()).orElseThrow();

        SensorSnapshotAvro second = aggregatorService
                .updateState(createSensorEvent(OTHER_HUB_ID, SENSOR_ID, TIMESTAMP, createMotionPayload(true)))
                .orElseThrow();

        assertAll(
                () -> assertThat(second).isNotSameAs(first),
                () -> assertThat(first.getHubId()).isEqualTo(HUB_ID),
                () -> assertThat(second.getHubId()).isEqualTo(OTHER_HUB_ID),
                () -> assertThat(first.getSensorState()).hasSize(1),
                () -> assertThat(second.getSensorState()).hasSize(1)
        );
    }

    private SensorEventAvro createMotionSensorEvent() {
        return createSensorEvent(HUB_ID, SENSOR_ID, TIMESTAMP, createMotionPayload(true));
    }

    private SensorEventAvro createSensorEvent(String sensorId, Instant timestamp, Object payload) {
        return createSensorEvent(HUB_ID, sensorId, timestamp, payload);
    }

    private SensorEventAvro createSensorEvent(String hubId, String sensorId, Instant timestamp, Object payload) {
        return SensorEventAvro.newBuilder()
                .setId(sensorId)
                .setHubId(hubId)
                .setTimestamp(timestamp)
                .setPayload(payload)
                .build();
    }

    private MotionSensorEventAvro createMotionPayload(boolean motion) {
        return MotionSensorEventAvro.newBuilder()
                .setLinkQuality(96)
                .setMotion(motion)
                .setVoltage(88)
                .build();
    }

    private SwitchSensorEventAvro createSwitchPayload(boolean state) {
        return SwitchSensorEventAvro.newBuilder()
                .setState(state)
                .build();
    }
}