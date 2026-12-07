package ru.yandex.practicum.analyzer.kafka.properties;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

public class AnalyzerKafkaPropertiesTest {
    private static final String HUBS_TOPIC = "telemetry.hubs.v1";
    private static final String SNAPSHOTS_TOPIC = "telemetry.snapshots.v1";
    private static final String HUB_GROUP_ID = "hub-group";
    private static final String SNAPSHOT_GROUP_ID = "snapshot-group";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfiguration.class);

    @Test
    void testBindWithCorrectProperties() {
        contextRunner
                .withPropertyValues(
                        "analyzer.kafka.topics.hubs=" + HUBS_TOPIC,
                        "analyzer.kafka.topics.snapshots=" + SNAPSHOTS_TOPIC,
                        "analyzer.kafka.hub-consumer.group-id=" + HUB_GROUP_ID,
                        "analyzer.kafka.snapshot-consumer.group-id=" + SNAPSHOT_GROUP_ID
                )
                .run(context -> {
                    assertThat(context).hasSingleBean(AnalyzerKafkaProperties.class);
                    AnalyzerKafkaProperties properties = context.getBean(AnalyzerKafkaProperties.class);
                    assertAll(
                            () -> assertThat(properties.topics().hubs()).isEqualTo(HUBS_TOPIC),
                            () -> assertThat(properties.topics().snapshots()).isEqualTo(SNAPSHOTS_TOPIC),
                            () -> assertThat(properties.hubConsumer().groupId()).isEqualTo(HUB_GROUP_ID),
                            () -> assertThat(properties.snapshotConsumer().groupId()).isEqualTo(SNAPSHOT_GROUP_ID)
                    );
                });
    }

    @EnableConfigurationProperties(AnalyzerKafkaProperties.class)
    static class PropertiesConfiguration {}
}
