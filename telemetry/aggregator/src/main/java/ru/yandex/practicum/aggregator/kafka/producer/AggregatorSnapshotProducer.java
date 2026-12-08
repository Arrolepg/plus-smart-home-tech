package ru.yandex.practicum.aggregator.kafka.producer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.aggregator.kafka.properties.AggregatorKafkaProperties;
import ru.yandex.practicum.kafka.telemetry.event.SensorSnapshotAvro;

@Slf4j
@Component
@RequiredArgsConstructor
public class AggregatorSnapshotProducer {
    private final KafkaTemplate<String, SpecificRecordBase> kafkaTemplate;
    private final AggregatorKafkaProperties kafkaProperties;

    public void send(SensorSnapshotAvro snapshotAvro) {
        String topic = kafkaProperties.topics().snapshots();
        ProducerRecord<String, SpecificRecordBase> record = new ProducerRecord<>(
                topic,
                null,
                snapshotAvro.getTimestamp().toEpochMilli(),
                snapshotAvro.getHubId(),
                snapshotAvro
        );

        kafkaTemplate.send(record)
                .whenComplete(
                        (result, exception) -> {
                            if (exception != null) {
                                log.error("Failed to send into topic = {}: {}",
                                        topic, exception.getMessage(), exception);
                            } else {
                                RecordMetadata metadata = result.getRecordMetadata();
                                log.debug("Send into topic = {}, partition = {}, offset = {}",
                                        topic, metadata.partition(), metadata.offset());
                            }
                        }
                );
    }

    public void flush() {
        kafkaTemplate.flush();
    }
}
