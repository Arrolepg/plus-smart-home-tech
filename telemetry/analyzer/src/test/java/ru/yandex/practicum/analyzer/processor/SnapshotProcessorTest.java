package ru.yandex.practicum.analyzer.processor;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.WakeupException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.analyzer.kafka.properties.AnalyzerKafkaProperties;
import ru.yandex.practicum.analyzer.service.snapshot.SnapshotAnalyzerService;
import ru.yandex.practicum.kafka.telemetry.event.SensorSnapshotAvro;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SnapshotProcessorTest {
    private static final String SNAPSHOTS_TOPIC = "telemetry.snapshots.v1";
    private static final String HUB_ID = "hub-1";

    @Mock
    private Consumer<String, SensorSnapshotAvro> snapshotConsumer;

    @Mock
    private SnapshotAnalyzerService snapshotAnalyzerService;

    @Mock
    private AnalyzerKafkaProperties kafkaProperties;

    @Mock
    private AnalyzerKafkaProperties.Topics topics;

    @InjectMocks
    private SnapshotProcessor processor;

    @Test
    void testStartProcessesRecordsAndShutsDownGracefully() {
        when(kafkaProperties.topics()).thenReturn(topics);
        when(topics.snapshots()).thenReturn(SNAPSHOTS_TOPIC);

        SensorSnapshotAvro snapshot = SensorSnapshotAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(Instant.now())
                .setSensorState(Map.of())
                .build();
        ConsumerRecord<String, SensorSnapshotAvro> record = new ConsumerRecord<>(SNAPSHOTS_TOPIC, 0, 0L, "key", snapshot);
        TopicPartition partition = new TopicPartition(SNAPSHOTS_TOPIC, 0);
        ConsumerRecords<String, SensorSnapshotAvro> records = new ConsumerRecords<>(Map.of(partition, List.of(record)));

        when(snapshotConsumer.poll(any(Duration.class)))
                .thenReturn(records)
                .thenThrow(new WakeupException());

        processor.start();

        verify(snapshotConsumer).subscribe(List.of(SNAPSHOTS_TOPIC));
        verify(snapshotAnalyzerService).analyze(snapshot);
        verify(snapshotConsumer).commitSync(any(Map.class));
        verify(snapshotConsumer).close();
    }

    @Test
    void testShutdownCallsWakeup() {
        processor.shutdown();
        verify(snapshotConsumer).wakeup();
    }
}