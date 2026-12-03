package ru.yandex.practicum.aggregator.kafka.config;

import org.apache.kafka.clients.consumer.Consumer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.ConsumerFactory;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;

@Configuration
public class KafkaConfig {
    @Bean
    public Consumer<String, SensorEventAvro> sensorEventConsumer(
            ConsumerFactory<String, SensorEventAvro> consumerFactory) {
        return consumerFactory.createConsumer();
    }
}
