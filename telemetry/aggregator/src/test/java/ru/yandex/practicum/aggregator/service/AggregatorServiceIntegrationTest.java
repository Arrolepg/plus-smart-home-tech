package ru.yandex.practicum.aggregator.service;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ru.yandex.practicum.aggregator.AbstractIntegrationTest;
import ru.yandex.practicum.aggregator.kafka.producer.AggregatorSnapshotProducer;
import ru.yandex.practicum.kafka.telemetry.event.MotionSensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorSnapshotAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorStateAvro;
import ru.yandex.practicum.kafka.telemetry.event.SwitchSensorEventAvro;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public class AggregatorServiceIntegrationTest extends AbstractIntegrationTest {
    private static final Instant TIMESTAMP = Instant.parse("2026-11-22T10:00:00.000Z");
    private static final Instant OLD_TIMESTAMP = Instant.parse("2026-11-22T09:59:59.000Z");
    private static final Instant NEW_TIMESTAMP = Instant.parse("2026-11-22T10:00:01.000Z");
    private static final Instant LAST_TIMESTAMP = Instant.parse("2026-11-22T10:00:02.000Z");

    @Autowired
    private AggregatorService aggregatorService;

    @Autowired
    private AggregatorSnapshotProducer snapshotProducer;

    private String hubId;
    private String otherHubId;

    @BeforeEach
    void setUpHubId() {
        hubId = HUB_ID + "-" + UUID.randomUUID();
        otherHubId = OTHER_HUB_ID + "-" + UUID.randomUUID();
    }

    @Test
    void testUpdateStateWithMotionSensor() {
        Optional<SensorSnapshotAvro> snapshot = aggregatorService.updateState(createMotionSensorEvent());
        assertThat(snapshot).isPresent();

        snapshotProducer.send(snapshot.get());

        ConsumerRecord<String, byte[]> record = readSingle(snapshotsTopic());
        SensorSnapshotAvro event = decode(record.value(), SensorSnapshotAvro.class);
        SensorStateAvro state = event.getSensorState().get(SENSOR_ID);
        MotionSensorEventAvro payload = (MotionSensorEventAvro) state.getData();
        assertAll(
                () -> assertThat(record.key()).isEqualTo(hubId),
                () -> assertThat(event.getHubId()).isEqualTo(hubId),
                () -> assertThat(event.getTimestamp()).isEqualTo(TIMESTAMP),
                () -> assertThat(state.getTimestamp()).isEqualTo(TIMESTAMP),
                () -> assertThat(payload.getLinkQuality()).isEqualTo(96),
                () -> assertThat(payload.getMotion()).isTrue(),
                () -> assertThat(payload.getVoltage()).isEqualTo(88)
        );
    }

    @Test
    void testUpdateStateWithSwitchSensor() {
        Optional<SensorSnapshotAvro> snapshot = aggregatorService.updateState(createSwitchSensorEvent());
        assertThat(snapshot).isPresent();

        snapshotProducer.send(snapshot.get());

        ConsumerRecord<String, byte[]> record = readSingle(snapshotsTopic());
        SensorSnapshotAvro event = decode(record.value(), SensorSnapshotAvro.class);
        SensorStateAvro state = event.getSensorState().get(SENSOR_ID);
        assertAll(
                () -> assertThat(record.key()).isEqualTo(hubId),
                () -> assertThat(state.getData()).isInstanceOf(SwitchSensorEventAvro.class),
                () -> assertThat(((SwitchSensorEventAvro) state.getData()).getState()).isFalse()
        );
    }

    @Test
    void testUpdateStateWithSeveralSensorsInSnapshot() {
        sendSnapshot(createMotionSensorEvent());
        sendSnapshot(createSensorEvent(OTHER_SENSOR_ID, NEW_TIMESTAMP, createSwitchPayload(true)));

        List<ConsumerRecord<String, byte[]>> records = readRecords(snapshotsTopic(), 2);
        SensorSnapshotAvro event = decode(records.getLast().value(), SensorSnapshotAvro.class);
        assertAll(
                () -> assertThat(event.getTimestamp()).isEqualTo(NEW_TIMESTAMP),
                () -> assertThat(event.getSensorState()).hasSize(2),
                () -> assertThat(event.getSensorState()).containsKeys(SENSOR_ID, OTHER_SENSOR_ID),
                () -> assertThat(event.getSensorState().get(SENSOR_ID).getData())
                        .isInstanceOf(MotionSensorEventAvro.class),
                () -> assertThat(event.getSensorState().get(OTHER_SENSOR_ID).getData())
                        .isInstanceOf(SwitchSensorEventAvro.class)
        );
    }

    @Test
    void testUpdateStateWithChangedPayload() {
        sendSnapshot(createMotionSensorEvent());
        sendSnapshot(createSensorEvent(SENSOR_ID, NEW_TIMESTAMP, createMotionPayload(false)));

        List<ConsumerRecord<String, byte[]>> records = readRecords(snapshotsTopic(), 2);
        SensorSnapshotAvro event = decode(records.getLast().value(), SensorSnapshotAvro.class);
        MotionSensorEventAvro payload = (MotionSensorEventAvro) event.getSensorState().get(SENSOR_ID).getData();
        assertAll(
                () -> assertThat(event.getTimestamp()).isEqualTo(NEW_TIMESTAMP),
                () -> assertThat(event.getSensorState()).hasSize(1),
                () -> assertThat(payload.getMotion()).isFalse()
        );
    }

    @Test
    void testUpdateStateWithSamePayloadNotSendingSnapshot() {
        sendSnapshot(createMotionSensorEvent());
        readSingle(snapshotsTopic());

        Optional<SensorSnapshotAvro> snapshot = aggregatorService
                .updateState(createSensorEvent(SENSOR_ID, NEW_TIMESTAMP, createMotionPayload(true)));
        snapshot.ifPresent(snapshotProducer::send);

        assertAll(
                () -> assertThat(snapshot).isEmpty(),
                () -> assertNoRecords(snapshotsTopic())
        );
    }

    @Test
    void testUpdateStateWithOlderEventNotSendingSnapshot() {
        sendSnapshot(createMotionSensorEvent());
        readSingle(snapshotsTopic());

        Optional<SensorSnapshotAvro> snapshot = aggregatorService
                .updateState(createSensorEvent(SENSOR_ID, OLD_TIMESTAMP, createSwitchPayload(true)));
        snapshot.ifPresent(snapshotProducer::send);

        assertAll(
                () -> assertThat(snapshot).isEmpty(),
                () -> assertNoRecords(snapshotsTopic())
        );
    }

    @Test
    void testUpdateStateWithNotWritingToSensorsTopic() {
        sendSnapshot(createMotionSensorEvent());

        readSingle(snapshotsTopic());

        assertNoRecords(sensorsTopic());
    }

    @Test
    void testUpdateStateWithSameHubIdGoToSamePartition() {
        sendSnapshot(createMotionSensorEvent());
        sendSnapshot(createSensorEvent(SENSOR_ID, NEW_TIMESTAMP, createMotionPayload(false)));
        sendSnapshot(createSensorEvent(SENSOR_ID, LAST_TIMESTAMP, createMotionPayload(true)));

        List<ConsumerRecord<String, byte[]>> records = readRecords(snapshotsTopic(), 3);
        int expectedPartition = records.getFirst().partition();
        assertAll(
                () -> assertThat(records).extracting(ConsumerRecord::key).containsOnly(hubId),
                () -> assertThat(records).extracting(ConsumerRecord::partition).containsOnly(expectedPartition),
                () -> assertThat(records).extracting(ConsumerRecord::offset).isSorted()
        );
    }

    @Test
    void testUpdateStateWithDifferentHubIds() {
        sendSnapshot(createMotionSensorEvent());
        sendSnapshot(createSensorEvent(otherHubId, SENSOR_ID, TIMESTAMP, createMotionPayload(true)));

        List<ConsumerRecord<String, byte[]>> records = readRecords(snapshotsTopic(), 2);
        assertAll(
                () -> assertThat(records).extracting(ConsumerRecord::key)
                        .containsExactlyInAnyOrder(hubId, otherHubId),
                () -> assertThat(decode(records.getFirst().value(), SensorSnapshotAvro.class).getSensorState())
                        .hasSize(1),
                () -> assertThat(decode(records.getLast().value(), SensorSnapshotAvro.class).getSensorState())
                        .hasSize(1)
        );
    }

    @Test
    void testTopicsFromProperties() {
        assertAll(
                () -> assertThat(sensorsTopic()).isEqualTo(SENSORS_TOPIC),
                () -> assertThat(snapshotsTopic()).isEqualTo(SNAPSHOTS_TOPIC)
        );
    }

    private void sendSnapshot(SensorEventAvro event) {
        aggregatorService.updateState(event).ifPresent(snapshotProducer::send);
    }

    private SensorEventAvro createMotionSensorEvent() {
        return createSensorEvent(SENSOR_ID, TIMESTAMP, createMotionPayload(true));
    }

    private SensorEventAvro createSwitchSensorEvent() {
        return createSensorEvent(SENSOR_ID, TIMESTAMP, createSwitchPayload(false));
    }

    private SensorEventAvro createSensorEvent(String sensorId, Instant timestamp, Object payload) {
        return createSensorEvent(hubId, sensorId, timestamp, payload);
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