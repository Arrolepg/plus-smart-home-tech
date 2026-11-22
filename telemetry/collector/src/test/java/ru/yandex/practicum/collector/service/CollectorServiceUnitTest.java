package ru.yandex.practicum.collector.service;

import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.common.errors.SerializationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.collector.dto.hub.event.DeviceAddedEvent;
import ru.yandex.practicum.collector.dto.hub.event.DeviceRemovedEvent;
import ru.yandex.practicum.collector.dto.hub.type.DeviceType;
import ru.yandex.practicum.collector.dto.sensor.event.MotionSensorEvent;
import ru.yandex.practicum.collector.dto.sensor.event.SwitchSensorEvent;
import ru.yandex.practicum.collector.kafka.producer.KafkaEventProducer;
import ru.yandex.practicum.kafka.telemetry.event.DeviceAddedEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.DeviceRemovedEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.DeviceTypeAvro;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.MotionSensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SwitchSensorEventAvro;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
public class CollectorServiceUnitTest {
    private static final String HUB_ID = "hub-1";
    private static final String DEVICE_ID = "device-1";
    private static final String SENSOR_ID = "sensor-1";
    private static final Instant TIMESTAMP = Instant.parse("2026-11-22T10:00:00.000Z");

    @Mock
    private KafkaEventProducer kafkaEventProducer;

    @InjectMocks
    private CollectorServiceImpl collectorService;

    @Test
    void testCollectHubEventWithDeviceAdded() {
        collectorService.collectHubEvent(createDeviceAddedEvent());

        HubEventAvro event = (HubEventAvro) captureHubEvent();
        DeviceAddedEventAvro payload = (DeviceAddedEventAvro) event.getPayload();

        assertAll(
                () -> assertThat(event.getHubId()).isEqualTo(HUB_ID),
                () -> assertThat(event.getTimestamp()).isEqualTo(TIMESTAMP),
                () -> assertThat(payload.getId()).isEqualTo(DEVICE_ID),
                () -> assertThat(payload.getType()).isEqualTo(DeviceTypeAvro.MOTION_SENSOR)
        );
        verifyNoMoreInteractions(kafkaEventProducer);
    }

    @Test
    void testCollectHubEventWithDeviceRemoved() {
        collectorService.collectHubEvent(createDeviceRemovedEvent());

        HubEventAvro event = (HubEventAvro) captureHubEvent();

        assertAll(
                () -> assertThat(event.getHubId()).isEqualTo(HUB_ID),
                () -> assertThat(event.getPayload()).isInstanceOf(DeviceRemovedEventAvro.class),
                () -> assertThat(((DeviceRemovedEventAvro) event.getPayload()).getId()).isEqualTo(DEVICE_ID)
        );
        verifyNoMoreInteractions(kafkaEventProducer);
    }

    @Test
    void testCollectSensorEventWithMotionSensor() {
        collectorService.collectSensorEvent(createMotionSensorEvent());

        SensorEventAvro event = (SensorEventAvro) captureSensorEvent();
        MotionSensorEventAvro payload = (MotionSensorEventAvro) event.getPayload();

        assertAll(
                () -> assertThat(event.getId()).isEqualTo(SENSOR_ID),
                () -> assertThat(event.getHubId()).isEqualTo(HUB_ID),
                () -> assertThat(event.getTimestamp()).isEqualTo(TIMESTAMP),
                () -> assertThat(payload.getLinkQuality()).isEqualTo(96),
                () -> assertThat(payload.getMotion()).isTrue(),
                () -> assertThat(payload.getVoltage()).isEqualTo(88)
        );
        verifyNoMoreInteractions(kafkaEventProducer);
    }

    @Test
    void testCollectSensorEventWithSwitchSensor() {
        collectorService.collectSensorEvent(createSwitchSensorEvent());

        SensorEventAvro event = (SensorEventAvro) captureSensorEvent();

        assertAll(
                () -> assertThat(event.getId()).isEqualTo(SENSOR_ID),
                () -> assertThat(event.getPayload()).isInstanceOf(SwitchSensorEventAvro.class),
                () -> assertThat(((SwitchSensorEventAvro) event.getPayload()).getState()).isFalse()
        );
        verifyNoMoreInteractions(kafkaEventProducer);
    }

    @Test
    void testCollectHubEventWithNotSendingSensorEvent() {
        collectorService.collectHubEvent(createDeviceAddedEvent());

        verify(kafkaEventProducer).sendHubEvent(eq(HUB_ID), any(SpecificRecordBase.class));
        verify(kafkaEventProducer, never()).sendSensorEvent(anyString(), any());
    }

    @Test
    void testCollectSensorEventWithNotSendingHubEvent() {
        collectorService.collectSensorEvent(createMotionSensorEvent());

        verify(kafkaEventProducer).sendSensorEvent(eq(HUB_ID), any(SpecificRecordBase.class));
        verify(kafkaEventProducer, never()).sendHubEvent(anyString(), any());
    }

    @Test
    void testCollectHubEventWithProducerException() {
        doThrow(new SerializationException("Serialization error"))
                .when(kafkaEventProducer).sendHubEvent(anyString(), any());

        assertThatThrownBy(() -> collectorService.collectHubEvent(createDeviceAddedEvent()))
                .isInstanceOf(SerializationException.class);
    }

    @Test
    void testCollectSensorEventWithProducerException() {
        doThrow(new SerializationException("Serialization error"))
                .when(kafkaEventProducer).sendSensorEvent(anyString(), any());

        assertThatThrownBy(() -> collectorService.collectSensorEvent(createMotionSensorEvent()))
                .isInstanceOf(SerializationException.class);
    }

    private SpecificRecordBase captureHubEvent() {
        ArgumentCaptor<SpecificRecordBase> captor = ArgumentCaptor.forClass(SpecificRecordBase.class);
        verify(kafkaEventProducer).sendHubEvent(eq(HUB_ID), captor.capture());
        verify(kafkaEventProducer, never()).sendSensorEvent(anyString(), any());
        return captor.getValue();
    }

    private SpecificRecordBase captureSensorEvent() {
        ArgumentCaptor<SpecificRecordBase> captor = ArgumentCaptor.forClass(SpecificRecordBase.class);
        verify(kafkaEventProducer).sendSensorEvent(eq(HUB_ID), captor.capture());
        verify(kafkaEventProducer, never()).sendHubEvent(anyString(), any());
        return captor.getValue();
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