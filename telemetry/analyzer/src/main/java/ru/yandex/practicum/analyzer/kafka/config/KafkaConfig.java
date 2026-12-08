package ru.yandex.practicum.analyzer.kafka.config;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import ru.yandex.practicum.analyzer.kafka.properties.AnalyzerKafkaProperties;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorSnapshotAvro;

import java.util.Map;

@Configuration
public class KafkaConfig {
    @Bean
    public ConsumerFactory<String, HubEventAvro> hubConsumerFactory(KafkaProperties kafkaProperties,
                                                                    AnalyzerKafkaProperties analyzerKafkaProperties) {
        Map<String, Object> properties = kafkaProperties.buildConsumerProperties(null);
        AnalyzerKafkaProperties.ConsumerProperties consumerProperties = analyzerKafkaProperties.hubConsumer();

        putProperties(properties, consumerProperties);

        return new DefaultKafkaConsumerFactory<>(properties);
    }

    @Bean
    public ConsumerFactory<String, SensorSnapshotAvro> snapshotConsumerFactory(KafkaProperties kafkaProperties,
                                                                    AnalyzerKafkaProperties analyzerKafkaProperties) {
        Map<String, Object> properties = kafkaProperties.buildConsumerProperties(null);
        AnalyzerKafkaProperties.ConsumerProperties consumerProperties = analyzerKafkaProperties.snapshotConsumer();

        putProperties(properties, consumerProperties);

        return new DefaultKafkaConsumerFactory<>(properties);
    }

    @Bean
    public Consumer<String, HubEventAvro> hubConsumer(ConsumerFactory<String, HubEventAvro> hubConsumerFactory) {
        return hubConsumerFactory.createConsumer();
    }

    @Bean
    public Consumer<String, SensorSnapshotAvro> snapshotConsumer(
            ConsumerFactory<String, SensorSnapshotAvro> snapshotConsumerFactory) {
        return snapshotConsumerFactory.createConsumer();
    }

    private void putProperties(Map<String, Object> properties,
                               AnalyzerKafkaProperties.ConsumerProperties consumerProperties) {
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, consumerProperties.groupId());
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, consumerProperties.autoOffsetReset());
        properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, consumerProperties.enableAutoCommit());
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, consumerProperties.keyDeserializer());
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, consumerProperties.valueDeserializer());
    }
}
