package ru.yandex.practicum.analyzer.kafka.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "analyzer.kafka")
public record AnalyzerKafkaProperties(
        Topics topics,
        ConsumerProperties hubConsumer,
        ConsumerProperties snapshotConsumer
) {
    public record Topics(String hubs, String snapshots) {}

    public record ConsumerProperties(
            String groupId,
            String autoOffsetReset,
            Boolean enableAutoCommit,
            String keyDeserializer,
            String valueDeserializer
    ) {}
}
