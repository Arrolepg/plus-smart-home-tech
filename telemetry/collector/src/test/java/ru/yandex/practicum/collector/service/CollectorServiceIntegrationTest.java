package ru.yandex.practicum.collector.service;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ru.yandex.practicum.collector.AbstractIntegrationTest;
import ru.yandex.practicum.collector.dto.hub.event.DeviceAddedEvent;
import ru.yandex.practicum.collector.dto.hub.event.DeviceRemovedEvent;
import ru.yandex.practicum.collector.dto.hub.type.DeviceType;
import ru.yandex.practicum.collector.dto.sensor.event.MotionSensorEvent;
import ru.yandex.practicum.collector.dto.sensor.event.SwitchSensorEvent;
import ru.yandex.practicum.kafka.telemetry.event.*;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public class CollectorServiceIntegrationTest extends AbstractIntegrationTest {
    private static final Instant TIMESTAMP = Instant.parse("2026-11-22T10:00:00.000Z");

    @Autowired
    private CollectorService collectorService;

    @Test
    void testCollectHubEventWithDeviceAdded() {
        collectorService.collectHubEvent(createDeviceAddedEvent());

        ConsumerRecord<String, byte[]> record = readSingle(hubsTopic());
        HubEventAvro event = decode(record.value(), HubEventAvro.class);
        DeviceAddedEventAvro payload = (DeviceAddedEventAvro) event.getPayload();

        assertAll(
                () -> assertThat(record.key()).isEqualTo(HUB_ID),
                () -> assertThat(event.getHubId()).isEqualTo(HUB_ID),
                () -> assertThat(payload.getId()).isEqualTo(DEVICE_ID),
                () -> assertThat(payload.getType()).isEqualTo(DeviceTypeAvro.MOTION_SENSOR)
        );
    }

    @Test
    void testCollectHubEventWithDeviceRemoved() {
        collectorService.collectHubEvent(createDeviceRemovedEvent());

        ConsumerRecord<String, byte[]> record = readSingle(hubsTopic());
        HubEventAvro event = decode(record.value(), HubEventAvro.class);

        assertAll(
                () -> assertThat(record.key()).isEqualTo(HUB_ID),
                () -> assertThat(event.getPayload()).isInstanceOf(DeviceRemovedEventAvro.class),
                () -> assertThat(((DeviceRemovedEventAvro) event.getPayload()).getId()).isEqualTo(DEVICE_ID)
        );
    }

    @Test
    void testCollectSensorEventWithMotionSensor() {
        collectorService.collectSensorEvent(createMotionSensorEvent());

        ConsumerRecord<String, byte[]> record = readSingle(sensorsTopic());
        SensorEventAvro event = decode(record.value(), SensorEventAvro.class);
        MotionSensorEventAvro payload = (MotionSensorEventAvro) event.getPayload();

        assertAll(
                () -> assertThat(record.key()).isEqualTo(HUB_ID),
                () -> assertThat(event.getId()).isEqualTo(SENSOR_ID),
                () -> assertThat(event.getHubId()).isEqualTo(HUB_ID),
                () -> assertThat(payload.getLinkQuality()).isEqualTo(96),
                () -> assertThat(payload.getMotion()).isTrue(),
                () -> assertThat(payload.getVoltage()).isEqualTo(88)
        );
    }

    @Test
    void testCollectSensorEventWithSwitchSensor() {
        collectorService.collectSensorEvent(createSwitchSensorEvent());

        ConsumerRecord<String, byte[]> record = readSingle(sensorsTopic());
        SensorEventAvro event = decode(record.value(), SensorEventAvro.class);

        assertAll(
                () -> assertThat(event.getPayload()).isInstanceOf(SwitchSensorEventAvro.class),
                () -> assertThat(((SwitchSensorEventAvro) event.getPayload()).getState()).isFalse()
        );
    }

    @Test
    void testCollectHubEventWithNotWritingToSensorsTopic() {
        collectorService.collectHubEvent(createDeviceAddedEvent());

        readSingle(hubsTopic());

        assertNoRecords(sensorsTopic());
    }

    @Test
    void testCollectSensorEventWithNotWritingToHubsTopic() {
        collectorService.collectSensorEvent(createMotionSensorEvent());

        readSingle(sensorsTopic());

        assertNoRecords(hubsTopic());
    }

    @Test
    void testCollectEventsWithSameHubIdGoToSamePartition() {
        collectorService.collectSensorEvent(createMotionSensorEvent());
        collectorService.collectSensorEvent(createSwitchSensorEvent());
        collectorService.collectSensorEvent(createMotionSensorEvent());

        List<ConsumerRecord<String, byte[]>> records = readRecords(sensorsTopic(), 3);

        int expectedPartition = records.getFirst().partition();

        assertAll(
                () -> assertThat(records).extracting(ConsumerRecord::key).containsOnly(HUB_ID),
                () -> assertThat(records).extracting(ConsumerRecord::partition).containsOnly(expectedPartition),
                () -> assertThat(records).extracting(ConsumerRecord::offset).isSorted()
        );
    }

    @Test
    void testCollectEventsWithDifferentHubIds() {
        MotionSensorEvent first = createMotionSensorEvent();
        MotionSensorEvent second = createMotionSensorEvent();
        second.setHubId(OTHER_HUB_ID);

        collectorService.collectSensorEvent(first);
        collectorService.collectSensorEvent(second);

        List<ConsumerRecord<String, byte[]>> records = readRecords(sensorsTopic(), 2);

        assertThat(records).extracting(ConsumerRecord::key)
                .containsExactlyInAnyOrder(HUB_ID, OTHER_HUB_ID);
    }

    @Test
    void testTopicsFromProperties() {
        assertAll(
                () -> assertThat(sensorsTopic()).isEqualTo(SENSORS_TOPIC),
                () -> assertThat(hubsTopic()).isEqualTo(HUBS_TOPIC)
        );
    }

    private DeviceAddedEvent createDeviceAddedEvent() {
        DeviceAddedEvent event = new DeviceAddedEvent();
        event.setHubId(HUB_ID);
        event.setId(DEVICE_ID);
        event.setDeviceType(DeviceType.MOTION_SENSOR);
        event.setTimestamp(TIMESTAMP);
        return event;
    }

    private DeviceRemovedEvent createDeviceRemovedEvent() {
        DeviceRemovedEvent event = new DeviceRemovedEvent();
        event.setHubId(HUB_ID);
        event.setId(DEVICE_ID);
        event.setTimestamp(TIMESTAMP);
        return event;
    }

    private MotionSensorEvent createMotionSensorEvent() {
        MotionSensorEvent event = new MotionSensorEvent();
        event.setHubId(HUB_ID);
        event.setId(SENSOR_ID);
        event.setLinkQuality(96);
        event.setMotion(true);
        event.setVoltage(88);
        event.setTimestamp(TIMESTAMP);
        return event;
    }

    private SwitchSensorEvent createSwitchSensorEvent() {
        SwitchSensorEvent event = new SwitchSensorEvent();
        event.setHubId(HUB_ID);
        event.setId(SENSOR_ID);
        event.setState(false);
        event.setTimestamp(TIMESTAMP);
        return event;
    }
}