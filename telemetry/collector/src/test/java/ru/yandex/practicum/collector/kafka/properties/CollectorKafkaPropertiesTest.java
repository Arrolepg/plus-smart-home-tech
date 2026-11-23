package ru.yandex.practicum.collector.kafka.properties;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public class CollectorKafkaPropertiesTest {
    private static final String SENSORS_TOPIC = "telemetry.sensors.v1";
    private static final String HUBS_TOPIC = "telemetry.hubs.v1";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfiguration.class);

    @Test
    void testBindWithCorrectProperties() {
        contextRunner
                .withPropertyValues(
                        "collector.kafka.topics.sensors=" + SENSORS_TOPIC,
                        "collector.kafka.topics.hubs=" + HUBS_TOPIC
                )
                .run(context -> {
                    assertThat(context).hasSingleBean(CollectorKafkaProperties.class);
                    CollectorKafkaProperties properties = context.getBean(CollectorKafkaProperties.class);
                    assertAll(
                            () -> assertThat(properties.topics()).isNotNull(),
                            () -> {
                                Assertions.assertNotNull(properties.topics());
                                assertThat(properties.topics().sensors()).isEqualTo(SENSORS_TOPIC);
                            },
                            () -> {
                                Assertions.assertNotNull(properties.topics());
                                assertThat(properties.topics().hubs()).isEqualTo(HUBS_TOPIC);
                            }
                    );
                });
    }

    @Test
    void testBindWithoutProperties() {
        contextRunner.run(context -> {
            CollectorKafkaProperties properties = context.getBean(CollectorKafkaProperties.class);
            assertThat(properties.topics()).isNull();
        });
    }

    @Test
    void testBindWithPartiallyConfiguredTopics() {
        contextRunner
                .withPropertyValues("collector.kafka.topics.sensors=" + SENSORS_TOPIC)
                .run(context -> {
                    CollectorKafkaProperties properties = context.getBean(CollectorKafkaProperties.class);
                    assertAll(
                            () -> assertThat(properties.topics().sensors()).isEqualTo(SENSORS_TOPIC),
                            () -> assertThat(properties.topics().hubs()).isNull()
                    );
                });
    }

    @EnableConfigurationProperties(CollectorKafkaProperties.class)
    static class PropertiesConfiguration {
    }
}