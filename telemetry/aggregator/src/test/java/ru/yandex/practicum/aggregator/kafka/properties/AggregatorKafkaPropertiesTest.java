package ru.yandex.practicum.aggregator.kafka.properties;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public class AggregatorKafkaPropertiesTest {
    private static final String SENSORS_TOPIC = "telemetry.sensors.v1";
    private static final String SNAPSHOTS_TOPIC = "telemetry.snapshots.v1";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfiguration.class);

    @Test
    void testBindWithCorrectProperties() {
        contextRunner
                .withPropertyValues(
                        "aggregator.kafka.topics.sensors=" + SENSORS_TOPIC,
                        "aggregator.kafka.topics.snapshots=" + SNAPSHOTS_TOPIC
                )
                .run(context -> {
                    assertThat(context).hasSingleBean(AggregatorKafkaProperties.class);
                    AggregatorKafkaProperties properties = context.getBean(AggregatorKafkaProperties.class);
                    assertAll(
                            () -> assertThat(properties.topics()).isNotNull(),
                            () -> {
                                Assertions.assertNotNull(properties.topics());
                                assertThat(properties.topics().sensors()).isEqualTo(SENSORS_TOPIC);
                            },
                            () -> {
                                Assertions.assertNotNull(properties.topics());
                                assertThat(properties.topics().snapshots()).isEqualTo(SNAPSHOTS_TOPIC);
                            }
                    );
                });
    }

    @Test
    void testBindWithoutProperties() {
        contextRunner.run(context -> {
            AggregatorKafkaProperties properties = context.getBean(AggregatorKafkaProperties.class);
            assertThat(properties.topics()).isNull();
        });
    }

    @Test
    void testBindWithPartiallyConfiguredTopics() {
        contextRunner
                .withPropertyValues("aggregator.kafka.topics.sensors=" + SENSORS_TOPIC)
                .run(context -> {
                    AggregatorKafkaProperties properties = context.getBean(AggregatorKafkaProperties.class);
                    assertAll(
                            () -> assertThat(properties.topics().sensors()).isEqualTo(SENSORS_TOPIC),
                            () -> assertThat(properties.topics().snapshots()).isNull()
                    );
                });
    }

    @EnableConfigurationProperties(AggregatorKafkaProperties.class)
    static class PropertiesConfiguration {
    }
}
