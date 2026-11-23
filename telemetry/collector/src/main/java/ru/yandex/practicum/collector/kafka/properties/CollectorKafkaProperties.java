package ru.yandex.practicum.collector.kafka.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "collector.kafka")
public record CollectorKafkaProperties(Topics topics) {
    public record Topics(String sensors, String hubs) {
    }
}
