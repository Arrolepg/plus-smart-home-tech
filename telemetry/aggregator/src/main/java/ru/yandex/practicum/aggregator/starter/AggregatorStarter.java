package ru.yandex.practicum.aggregator.starter;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.WakeupException;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.aggregator.kafka.producer.AggregatorSnapshotProducer;
import ru.yandex.practicum.aggregator.kafka.properties.AggregatorKafkaProperties;
import ru.yandex.practicum.aggregator.service.AggregatorService;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AggregatorStarter {
    private final Consumer<String, SensorEventAvro> sensorEventConsumer;
    private final AggregatorService aggregatorService;
    private final AggregatorSnapshotProducer snapshotProducer;
    private final AggregatorKafkaProperties kafkaProperties;

    @PostConstruct
    public void registerShutdownHook() {
        Runtime.getRuntime().addShutdownHook(new Thread(
                () -> {
                    log.info("Received shutdown signal");
                    sensorEventConsumer.wakeup();
                }
        ));
    }

    public void start() {
        try {
            sensorEventConsumer.subscribe(List.of(kafkaProperties.topics().sensors()));
            log.info("Subscribed to {} topics", kafkaProperties.topics().sensors());

            while (true) {
                ConsumerRecords<String, SensorEventAvro> records = sensorEventConsumer.poll(Duration.ofMillis(1000));

                for (ConsumerRecord<String, SensorEventAvro> record : records) {
                    if (record.value() == null) {
                        continue;
                    }
                    aggregatorService.updateState(record.value())
                            .ifPresent(snapshotProducer::send);
                }

                if (!records.isEmpty()) {
                    snapshotProducer.flush();

                    Map<TopicPartition, OffsetAndMetadata> offsets = new HashMap<>();

                    records.partitions().forEach(
                            topicPartition -> {
                                List<ConsumerRecord<String, SensorEventAvro>> list = records.records(topicPartition);
                                if (!list.isEmpty()) {
                                    long last = list.getLast().offset();
                                    offsets.put(topicPartition, new OffsetAndMetadata(last + 1));
                                }
                            }
                    );

                    sensorEventConsumer.commitSync(offsets);
                }
            }
        } catch (WakeupException e) {
            log.info("Consumer shutting down");
        } catch (Exception e) {
            log.error("Error while processing sensor events", e);
        } finally {
            try {
                snapshotProducer.flush();
            } catch (Exception e) {
                log.error("Error while flushing producer", e);
            } finally {
                log.info("Closing consumer");
                sensorEventConsumer.close();
            }
        }
    }
}
