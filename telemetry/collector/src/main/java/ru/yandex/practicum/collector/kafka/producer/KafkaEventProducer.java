package ru.yandex.practicum.collector.kafka.producer;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.collector.kafka.properties.CollectorKafkaProperties;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaEventProducer {
    private final KafkaTemplate<String, SpecificRecordBase> kafkaTemplate;
    private final CollectorKafkaProperties kafkaProperties;

    public void sendSensorEvent(String hubId, Instant timestamp, SpecificRecordBase event) {
        sendEvent(kafkaProperties.topics().sensors(), timestamp, hubId, event);
    }

    public void sendHubEvent(String hubId, Instant timestamp, SpecificRecordBase event) {
        sendEvent(kafkaProperties.topics().hubs(), timestamp, hubId, event);
    }

    private void sendEvent(String topic, Instant timestamp, String key, SpecificRecordBase event) {
        ProducerRecord<String, SpecificRecordBase> record = new ProducerRecord<>(
                topic,
                null,
                timestamp.toEpochMilli(),
                key,
                event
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
}
