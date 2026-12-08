package ru.yandex.practicum.analyzer.kafka.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.kafka.core.ConsumerFactory;
import ru.yandex.practicum.analyzer.kafka.properties.AnalyzerKafkaProperties;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class KafkaConfigTest {
    private static final String GROUP_ID = "test-group";
    private static final String AUTO_OFFSET = "earliest";
    private static final Boolean AUTO_COMMIT = false;
    private static final String KEY_DESERIALIZER = "org.apache.kafka.common.serialization.StringDeserializer";
    private static final String VALUE_DESERIALIZER = "ru.yandex.practicum.kafka.deserializer.HubEventDeserializer";

    @Mock
    private KafkaProperties kafkaProperties;

    @Mock
    private AnalyzerKafkaProperties analyzerKafkaProperties;

    @Mock
    private AnalyzerKafkaProperties.ConsumerProperties consumerProperties;

    @InjectMocks
    private KafkaConfig kafkaConfig;

    @Test
    void testHubConsumerFactoryProperties() {
        Map<String, Object> defaultProps = new HashMap<>();
        when(kafkaProperties.buildConsumerProperties(null)).thenReturn(defaultProps);
        when(analyzerKafkaProperties.hubConsumer()).thenReturn(consumerProperties);

        when(consumerProperties.groupId()).thenReturn(GROUP_ID);
        when(consumerProperties.autoOffsetReset()).thenReturn(AUTO_OFFSET);
        when(consumerProperties.enableAutoCommit()).thenReturn(AUTO_COMMIT);
        when(consumerProperties.keyDeserializer()).thenReturn(KEY_DESERIALIZER);
        when(consumerProperties.valueDeserializer()).thenReturn(VALUE_DESERIALIZER);

        ConsumerFactory<String, ?> factory = kafkaConfig.hubConsumerFactory(kafkaProperties, analyzerKafkaProperties);

        Map<String, Object> config = factory.getConfigurationProperties();
        assertThat(config)
                .containsEntry("group.id", GROUP_ID)
                .containsEntry("auto.offset.reset", AUTO_OFFSET)
                .containsEntry("enable.auto.commit", AUTO_COMMIT)
                .containsEntry("key.deserializer", KEY_DESERIALIZER)
                .containsEntry("value.deserializer", VALUE_DESERIALIZER);
    }
}