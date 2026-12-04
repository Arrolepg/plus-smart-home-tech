package ru.yandex.practicum.aggregator.starter;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.WakeupException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import ru.yandex.practicum.aggregator.kafka.producer.AggregatorSnapshotProducer;
import ru.yandex.practicum.aggregator.kafka.properties.AggregatorKafkaProperties;
import ru.yandex.practicum.aggregator.service.AggregatorService;
import ru.yandex.practicum.kafka.telemetry.event.MotionSensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorSnapshotAvro;
import ru.yandex.practicum.kafka.telemetry.event.SwitchSensorEventAvro;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AggregatorStarterUnitTest {
    private static final String SENSORS_TOPIC = "telemetry.sensors.v1";
    private static final String SNAPSHOTS_TOPIC = "telemetry.snapshots.v1";
    private static final String HUB_ID = "hub-1";
    private static final String OTHER_HUB_ID = "hub-2";
    private static final String SENSOR_ID = "sensor-1";
    private static final Instant TIMESTAMP = Instant.parse("2026-11-22T10:00:00.000Z");
    private static final Instant NEW_TIMESTAMP = Instant.parse("2026-11-22T10:00:01.000Z");
    private static final Duration POLL_TIMEOUT = Duration.ofMillis(1000);
    private static final String POLL_ERROR = "Poll failed";
    private static final String FLUSH_ERROR = "Flush failed";

    @Mock
    private Consumer<String, SensorEventAvro> sensorEventConsumer;

    @Mock
    private AggregatorService aggregatorService;

    @Mock
    private AggregatorSnapshotProducer snapshotProducer;

    @Captor
    private ArgumentCaptor<Map<TopicPartition, OffsetAndMetadata>> offsetsCaptor;

    private AggregatorStarter aggregatorStarter;

    @BeforeEach
    void setUp() {
        aggregatorStarter = new AggregatorStarter(sensorEventConsumer, aggregatorService, snapshotProducer,
                createProperties(SENSORS_TOPIC, SNAPSHOTS_TOPIC));
    }

    @Test
    void testStartWithSubscribeToSensorsTopic() {
        mockWakeup();

        aggregatorStarter.start();

        verify(sensorEventConsumer).subscribe(List.of(SENSORS_TOPIC));
        verify(sensorEventConsumer).poll(POLL_TIMEOUT);
        verify(sensorEventConsumer).close();
        verifyNoMoreInteractions(sensorEventConsumer);
    }

    @Test
    void testStartWithEmptyRecordsDoesNotCommit() {
        mockPoll(new ConsumerRecords<>(Map.of()));

        aggregatorStarter.start();

        verify(aggregatorService, never()).updateState(any());
        verify(snapshotProducer, never()).send(any());
        verify(snapshotProducer).flush();
        verify(sensorEventConsumer, never()).commitSync(anyMap());
        verify(sensorEventConsumer).close();
    }

    @Test
    void testStartWithSensorEventSendsSnapshot() {
        SensorEventAvro event = createMotionSensorEvent();
        SensorSnapshotAvro snapshot = createSnapshot(HUB_ID, TIMESTAMP);
        mockPoll(createRecords(createRecord(0, 0L, event)));
        when(aggregatorService.updateState(event)).thenReturn(Optional.of(snapshot));

        aggregatorStarter.start();

        verify(aggregatorService).updateState(event);
        verify(snapshotProducer).send(snapshot);
        verify(snapshotProducer, times(2)).flush();
        verify(sensorEventConsumer).close();
        verifyNoMoreInteractions(aggregatorService, snapshotProducer);
    }

    @Test
    void testStartWithEmptyStateDoesNotSendSnapshot() {
        SensorEventAvro event = createMotionSensorEvent();
        mockPoll(createRecords(createRecord(0, 0L, event)));
        when(aggregatorService.updateState(event)).thenReturn(Optional.empty());

        aggregatorStarter.start();

        verify(snapshotProducer, never()).send(any());
        verify(snapshotProducer, times(2)).flush();
        verify(sensorEventConsumer).commitSync(anyMap());
    }

    @Test
    void testStartWithSeveralEventsSendsAllSnapshots() {
        SensorEventAvro first = createMotionSensorEvent();
        SensorEventAvro second = createSwitchSensorEvent();
        SensorSnapshotAvro firstSnapshot = createSnapshot(HUB_ID, TIMESTAMP);
        SensorSnapshotAvro secondSnapshot = createSnapshot(OTHER_HUB_ID, NEW_TIMESTAMP);
        mockPoll(createRecords(createRecord(0, 0L, first), createRecord(0, 1L, second)));
        when(aggregatorService.updateState(first)).thenReturn(Optional.of(firstSnapshot));
        when(aggregatorService.updateState(second)).thenReturn(Optional.of(secondSnapshot));

        aggregatorStarter.start();

        verify(snapshotProducer).send(firstSnapshot);
        verify(snapshotProducer).send(secondSnapshot);
        verify(snapshotProducer, times(2)).flush();
    }

    @Test
    void testStartWithNullRecordValueSkipsEvent() {
        mockPoll(createRecords(createRecord(0, 0L, null)));

        aggregatorStarter.start();

        verify(aggregatorService, never()).updateState(any());
        verify(snapshotProducer, never()).send(any());
        assertThat(captureOffsets())
                .containsExactly(entry(new TopicPartition(SENSORS_TOPIC, 0), new OffsetAndMetadata(1L)));
    }

    @Test
    void testStartWithCommitSyncOffsetOfLastRecord() {
        SensorEventAvro event = createMotionSensorEvent();
        mockPoll(createRecords(
                createRecord(0, 5L, event),
                createRecord(0, 6L, event),
                createRecord(0, 7L, event)
        ));
        when(aggregatorService.updateState(any())).thenReturn(Optional.empty());

        aggregatorStarter.start();

        assertThat(captureOffsets())
                .containsExactly(entry(new TopicPartition(SENSORS_TOPIC, 0), new OffsetAndMetadata(8L)));
    }

    @Test
    void testStartWithCommitSyncOffsetsForSeveralPartitions() {
        SensorEventAvro event = createMotionSensorEvent();
        mockPoll(createRecords(
                createRecord(0, 0L, event),
                createRecord(0, 1L, event),
                createRecord(1, 9L, event)
        ));
        when(aggregatorService.updateState(any())).thenReturn(Optional.empty());

        aggregatorStarter.start();

        assertThat(captureOffsets()).containsOnly(
                entry(new TopicPartition(SENSORS_TOPIC, 0), new OffsetAndMetadata(2L)),
                entry(new TopicPartition(SENSORS_TOPIC, 1), new OffsetAndMetadata(10L))
        );
    }

    @Test
    void testStartWithWakeupExceptionLogsShutdown() {
        ListAppender<ILoggingEvent> appender = attachAppender(Level.INFO);
        try {
            mockWakeup();

            aggregatorStarter.start();

            assertThat(appender.list)
                    .anyMatch(entry -> entry.getLevel() == Level.INFO
                            && entry.getFormattedMessage().contains("Consumer shutting down"));
        } finally {
            detachAppender(appender);
        }
    }

    @Test
    void testStartWithUnexpectedExceptionLogsError() {
        ListAppender<ILoggingEvent> appender = attachAppender(Level.ERROR);
        try {
            when(sensorEventConsumer.poll(any(Duration.class))).thenThrow(new IllegalStateException(POLL_ERROR));

            assertThatCode(() -> aggregatorStarter.start()).doesNotThrowAnyException();

            assertThat(appender.list)
                    .anyMatch(entry -> entry.getLevel() == Level.ERROR
                            && entry.getFormattedMessage().contains("Error while processing sensor events"));
            verify(sensorEventConsumer).close();
        } finally {
            detachAppender(appender);
        }
    }

    @Test
    void testStartWithFlushExceptionStillClosesConsumer() {
        ListAppender<ILoggingEvent> appender = attachAppender(Level.ERROR);
        try {
            mockWakeup();
            doThrow(new IllegalStateException(FLUSH_ERROR)).when(snapshotProducer).flush();

            assertThatCode(() -> aggregatorStarter.start()).doesNotThrowAnyException();

            assertThat(appender.list)
                    .anyMatch(entry -> entry.getLevel() == Level.ERROR
                            && entry.getFormattedMessage().contains("Error while flushing producer"));
            verify(sensorEventConsumer).close();
        } finally {
            detachAppender(appender);
        }
    }

    @Test
    void testRegisterShutdownHookWithoutConsumerInteractions() {
        assertThatCode(() -> aggregatorStarter.registerShutdownHook()).doesNotThrowAnyException();

        verifyNoInteractions(sensorEventConsumer);
    }

    private void mockWakeup() {
        when(sensorEventConsumer.poll(any(Duration.class))).thenThrow(new WakeupException());
    }

    private void mockPoll(ConsumerRecords<String, SensorEventAvro> records) {
        when(sensorEventConsumer.poll(any(Duration.class)))
                .thenReturn(records)
                .thenThrow(new WakeupException());
    }

    private Map<TopicPartition, OffsetAndMetadata> captureOffsets() {
        verify(sensorEventConsumer).commitSync(offsetsCaptor.capture());
        return offsetsCaptor.getValue();
    }

    private ListAppender<ILoggingEvent> attachAppender(Level level) {
        Logger logger = (Logger) LoggerFactory.getLogger(AggregatorStarter.class);
        logger.setLevel(level);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        return appender;
    }

    private void detachAppender(ListAppender<ILoggingEvent> appender) {
        ((Logger) LoggerFactory.getLogger(AggregatorStarter.class)).detachAppender(appender);
        appender.stop();
    }

    private AggregatorKafkaProperties createProperties(String sensors, String snapshots) {
        return new AggregatorKafkaProperties(new AggregatorKafkaProperties.Topics(sensors, snapshots));
    }

    private ConsumerRecord<String, SensorEventAvro> createRecord(int partition, long offset, SensorEventAvro event) {
        return new ConsumerRecord<>(SENSORS_TOPIC, partition, offset, HUB_ID, event);
    }

    @SafeVarargs
    private ConsumerRecords<String, SensorEventAvro> createRecords(ConsumerRecord<String, SensorEventAvro>... records) {
        Map<TopicPartition, List<ConsumerRecord<String, SensorEventAvro>>> partitions = new HashMap<>();
        for (ConsumerRecord<String, SensorEventAvro> record : records) {
            partitions.computeIfAbsent(new TopicPartition(record.topic(), record.partition()),
                    key -> new ArrayList<>()).add(record);
        }
        return new ConsumerRecords<>(partitions);
    }

    private SensorEventAvro createMotionSensorEvent() {
        return createSensorEvent(MotionSensorEventAvro.newBuilder()
                .setLinkQuality(96)
                .setMotion(true)
                .setVoltage(88)
                .build());
    }

    private SensorEventAvro createSwitchSensorEvent() {
        return createSensorEvent(SwitchSensorEventAvro.newBuilder()
                .setState(false)
                .build());
    }

    private SensorEventAvro createSensorEvent(Object payload) {
        return SensorEventAvro.newBuilder()
                .setId(SENSOR_ID)
                .setHubId(HUB_ID)
                .setTimestamp(TIMESTAMP)
                .setPayload(payload)
                .build();
    }

    private SensorSnapshotAvro createSnapshot(String hubId, Instant timestamp) {
        return SensorSnapshotAvro.newBuilder()
                .setHubId(hubId)
                .setTimestamp(timestamp)
                .setSensorState(new HashMap<>())
                .build();
    }
}