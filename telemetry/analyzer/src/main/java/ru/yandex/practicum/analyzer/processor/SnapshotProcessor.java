package ru.yandex.practicum.analyzer.processor;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.WakeupException;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.analyzer.kafka.properties.AnalyzerKafkaProperties;
import ru.yandex.practicum.analyzer.service.snapshot.SnapshotAnalyzerService;
import ru.yandex.practicum.kafka.telemetry.event.SensorSnapshotAvro;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class SnapshotProcessor {
    private final Consumer<String, SensorSnapshotAvro> snapshotConsumer;
    private final SnapshotAnalyzerService snapshotAnalyzerService;
    private final AnalyzerKafkaProperties kafkaProperties;

    @PreDestroy
    public void shutdown() {
        log.info("Shutting down SnapshotProcessor, waking up consumer");
        snapshotConsumer.wakeup();
    }

    public void start() {
        try {
            snapshotConsumer.subscribe(List.of(kafkaProperties.topics().snapshots()));
            log.info("Subscribed to {} topics", kafkaProperties.topics().snapshots());

            while (true) {
                ConsumerRecords<String, SensorSnapshotAvro> records = snapshotConsumer.poll(Duration.ofMillis(1000));

                for (ConsumerRecord<String, SensorSnapshotAvro> record : records) {
                    if (record.value() == null) {
                        continue;
                    }
                    snapshotAnalyzerService.analyze(record.value());
                }

                if (!records.isEmpty()) {
                    Map<TopicPartition, OffsetAndMetadata> offsets = new HashMap<>();

                    records.partitions().forEach(
                            topicPartition -> {
                                List<ConsumerRecord<String, SensorSnapshotAvro>> list = records.records(topicPartition);

                                if (!list.isEmpty()) {
                                    long last = list.getLast().offset();
                                    offsets.put(topicPartition, new OffsetAndMetadata(last + 1));
                                }
                            }
                    );

                    snapshotConsumer.commitSync(offsets);
                }
            }
        } catch (WakeupException e) {
            log.info("Consumer shutting down");
        } catch (Exception e) {
            log.error("Error while processing snapshots", e);
        } finally {
            log.info("Closing consumer");
            snapshotConsumer.close();
        }
    }
}