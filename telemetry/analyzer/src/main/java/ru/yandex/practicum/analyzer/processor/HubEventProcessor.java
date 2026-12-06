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
import ru.yandex.practicum.analyzer.service.hub.HubEventService;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class HubEventProcessor implements Runnable {
    private final Consumer<String, HubEventAvro> hubConsumer;
    private final HubEventService hubEventService;
    private final AnalyzerKafkaProperties kafkaProperties;

    @PreDestroy
    public void shutdown() {
        log.info("Shutting down HubEventProcessor, waking up consumer");
        hubConsumer.wakeup();
    }

    @Override
    public void run() {
        try {
            hubConsumer.subscribe(List.of(kafkaProperties.topics().hubs()));
            log.info("Subscribed to {} topics", kafkaProperties.topics().hubs());

            while (true) {
                ConsumerRecords<String, HubEventAvro> records = hubConsumer.poll(Duration.ofMillis(1000));

                for (ConsumerRecord<String, HubEventAvro> record : records) {
                    if (record.value() == null) {
                        continue;
                    }
                    hubEventService.process(record.value());
                }

                if (!records.isEmpty()) {
                    Map<TopicPartition, OffsetAndMetadata> offsets = new HashMap<>();

                    records.partitions().forEach(
                            topicPartition -> {
                                List<ConsumerRecord<String, HubEventAvro>> list = records.records(topicPartition);

                                if (!list.isEmpty()) {
                                    long last = list.getLast().offset();
                                    offsets.put(topicPartition, new OffsetAndMetadata(last + 1));
                                }
                            }
                    );

                    hubConsumer.commitSync(offsets);
                }
            }
        } catch (WakeupException e) {
            log.info("Consumer shutting down");
        } catch (Exception e) {
            log.error("Error while processing hub events", e);
        } finally {
            log.info("Closing consumer");
            hubConsumer.close();
        }
    }
}