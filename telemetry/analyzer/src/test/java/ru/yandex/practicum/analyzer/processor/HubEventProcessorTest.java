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
import ru.yandex.practicum.analyzer.service.hub.HubEventService;
import ru.yandex.practicum.kafka.telemetry.event.DeviceAddedEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.DeviceTypeAvro;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HubEventProcessorTest {
    private static final String HUBS_TOPIC = "telemetry.hubs.v1";
    private static final String HUB_ID = "hub-1";
    private static final String SENSOR_ID = "sensor-1";

    @Mock
    private Consumer<String, HubEventAvro> hubConsumer;

    @Mock
    private HubEventService hubEventService;

    @Mock
    private AnalyzerKafkaProperties kafkaProperties;

    @Mock
    private AnalyzerKafkaProperties.Topics topics;

    @InjectMocks
    private HubEventProcessor processor;

    @Test
    void testRunProcessesRecordsAndShutsDownGracefully() {
        when(kafkaProperties.topics()).thenReturn(topics);
        when(topics.hubs()).thenReturn(HUBS_TOPIC);

        HubEventAvro event = HubEventAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(Instant.now())
                .setPayload(DeviceAddedEventAvro.newBuilder()
                        .setId(SENSOR_ID)
                        .setType(DeviceTypeAvro.CLIMATE_SENSOR))
                .build();
        ConsumerRecord<String, HubEventAvro> record = new ConsumerRecord<>(HUBS_TOPIC, 0, 0L, "key", event);
        TopicPartition partition = new TopicPartition(HUBS_TOPIC, 0);
        ConsumerRecords<String, HubEventAvro> records = new ConsumerRecords<>(Map.of(partition, List.of(record)));

        when(hubConsumer.poll(any(Duration.class)))
                .thenReturn(records)
                .thenThrow(new WakeupException());

        processor.run();

        verify(hubConsumer).subscribe(List.of(HUBS_TOPIC));
        verify(hubEventService).process(event);
        verify(hubConsumer).commitSync(any(Map.class));
        verify(hubConsumer).close();
    }

    @Test
    void testShutdownCallsWakeup() {
        processor.shutdown();
        verify(hubConsumer).wakeup();
    }
}