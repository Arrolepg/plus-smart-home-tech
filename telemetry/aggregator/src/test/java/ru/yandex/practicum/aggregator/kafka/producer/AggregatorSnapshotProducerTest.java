package ru.yandex.practicum.aggregator.kafka.producer;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.errors.SerializationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import ru.yandex.practicum.aggregator.kafka.properties.AggregatorKafkaProperties;
import ru.yandex.practicum.kafka.telemetry.event.MotionSensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorSnapshotAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorStateAvro;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AggregatorSnapshotProducerTest {
    private static final String SENSORS_TOPIC = "telemetry.sensors.v1";
    private static final String SNAPSHOTS_TOPIC = "telemetry.snapshots.v1";
    private static final String HUB_ID = "hub-1";
    private static final String SENSOR_ID = "sensor-1";
    private static final Instant TIMESTAMP = Instant.parse("2026-11-22T10:00:00.000Z");
    private static final int PARTITION = 1;
    private static final long OFFSET = 42L;
    private static final String BROKER_ERROR = "Broker is down";

    @Mock
    private KafkaTemplate<String, SpecificRecordBase> kafkaTemplate;

    @Captor
    private ArgumentCaptor<ProducerRecord<String, SpecificRecordBase>> recordArgumentCaptor;

    private AggregatorSnapshotProducer snapshotProducer;
    private SensorSnapshotAvro snapshot;

    @BeforeEach
    void setUp() {
        snapshotProducer = new AggregatorSnapshotProducer(kafkaTemplate, createProperties(SENSORS_TOPIC, SNAPSHOTS_TOPIC));
        snapshot = createSnapshot();
    }

    @Test
    void testSendWithCorrectTopicAndKey() {
        mockSuccessSend();

        snapshotProducer.send(snapshot);

        verify(kafkaTemplate).send(recordArgumentCaptor.capture());
        assertRecord(recordArgumentCaptor.getValue(), SNAPSHOTS_TOPIC, snapshot);
        verifyNoMoreInteractions(kafkaTemplate);
    }

    @Test
    void testSendWithCustomTopicsFromProperties() {
        mockSuccessSend();
        AggregatorSnapshotProducer producer = new AggregatorSnapshotProducer(kafkaTemplate,
                createProperties("s.custom.v1", "snapshots.custom.v1"));

        producer.send(snapshot);

        verify(kafkaTemplate).send(recordArgumentCaptor.capture());
        assertRecord(recordArgumentCaptor.getValue(), "snapshots.custom.v1", snapshot);
        verifyNoMoreInteractions(kafkaTemplate);
    }

    @Test
    void testSendWithSuccessLogsDebug() {
        ListAppender<ILoggingEvent> appender = attachAppender(Level.DEBUG);
        try {
            mockSuccessSend();

            snapshotProducer.send(snapshot);

            assertThat(appender.list)
                    .anyMatch(entry -> entry.getLevel() == Level.DEBUG
                            && entry.getFormattedMessage().contains(SNAPSHOTS_TOPIC)
                            && entry.getFormattedMessage().contains(String.valueOf(OFFSET)));
        } finally {
            detachAppender(appender);
        }
    }

    @Test
    void testSendWithBrokerErrorDoesNotThrow() {
        when(kafkaTemplate.send(anyProducerRecord()))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException(BROKER_ERROR)));

        assertThatCode(() -> snapshotProducer.send(snapshot))
                .doesNotThrowAnyException();

        verify(kafkaTemplate).send(recordArgumentCaptor.capture());
        assertRecord(recordArgumentCaptor.getValue(), SNAPSHOTS_TOPIC, snapshot);
    }

    @Test
    void testSendWithBrokerErrorLogsError() {
        ListAppender<ILoggingEvent> appender = attachAppender(Level.ERROR);
        try {
            when(kafkaTemplate.send(anyProducerRecord()))
                    .thenReturn(CompletableFuture.failedFuture(new RuntimeException(BROKER_ERROR)));

            snapshotProducer.send(snapshot);

            assertThat(appender.list)
                    .anyMatch(entry -> entry.getLevel() == Level.ERROR
                            && entry.getFormattedMessage().contains(SNAPSHOTS_TOPIC)
                            && entry.getFormattedMessage().contains(BROKER_ERROR));
        } finally {
            detachAppender(appender);
        }
    }

    @Test
    void testSendWithSerializationErrorThrowsSynchronously() {
        when(kafkaTemplate.send(anyProducerRecord()))
                .thenThrow(new SerializationException("Serialization error"));

        assertThatThrownBy(() -> snapshotProducer.send(snapshot))
                .isInstanceOf(SerializationException.class);
    }

    @Test
    void testFlushWithDelegationToKafkaTemplate() {
        snapshotProducer.flush();

        verify(kafkaTemplate).flush();
        verifyNoMoreInteractions(kafkaTemplate);
    }

    private void assertRecord(ProducerRecord<String, SpecificRecordBase> record,
                              String expectedTopic,
                              SensorSnapshotAvro expectedValue) {
        assertThat(record.topic()).isEqualTo(expectedTopic);
        assertThat(record.partition()).isNull();
        assertThat(record.timestamp()).isEqualTo(TIMESTAMP.toEpochMilli());
        assertThat(record.key()).isEqualTo(HUB_ID);
        assertThat(record.value()).isEqualTo(expectedValue);
    }

    private void mockSuccessSend() {
        RecordMetadata metadata = mock(RecordMetadata.class);
        when(metadata.partition()).thenReturn(PARTITION);
        when(metadata.offset()).thenReturn(OFFSET);
        SendResult<String, SpecificRecordBase> result = new SendResult<>(null, metadata);
        when(kafkaTemplate.send(anyProducerRecord()))
                .thenReturn(CompletableFuture.completedFuture(result));
    }

    private ProducerRecord<String, SpecificRecordBase> anyProducerRecord() {
        return ArgumentMatchers.any();
    }

    private ListAppender<ILoggingEvent> attachAppender(Level level) {
        Logger logger = (Logger) LoggerFactory.getLogger(AggregatorSnapshotProducer.class);
        logger.setLevel(level);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        return appender;
    }

    private void detachAppender(ListAppender<ILoggingEvent> appender) {
        ((Logger) LoggerFactory.getLogger(AggregatorSnapshotProducer.class)).detachAppender(appender);
        appender.stop();
    }

    private AggregatorKafkaProperties createProperties(String sensors, String snapshots) {
        return new AggregatorKafkaProperties(new AggregatorKafkaProperties.Topics(sensors, snapshots));
    }

    private SensorSnapshotAvro createSnapshot() {
        Map<String, SensorStateAvro> sensorState = new HashMap<>();
        sensorState.put(SENSOR_ID, SensorStateAvro.newBuilder()
                .setTimestamp(TIMESTAMP)
                .setData(MotionSensorEventAvro.newBuilder()
                        .setLinkQuality(96)
                        .setMotion(true)
                        .setVoltage(88)
                        .build())
                .build());
        return SensorSnapshotAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(TIMESTAMP)
                .setSensorState(sensorState)
                .build();
    }
}