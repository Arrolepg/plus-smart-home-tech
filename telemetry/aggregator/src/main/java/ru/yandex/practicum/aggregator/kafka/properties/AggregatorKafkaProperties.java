package ru.yandex.practicum.aggregator.kafka.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aggregator.kafka")
public record AggregatorKafkaProperties(Topics topics) {
    public record Topics(String sensors, String snapshots) {}
}
