package ru.yandex.practicum.collector.kafka.producer;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.errors.SerializationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import ru.yandex.practicum.collector.kafka.properties.CollectorKafkaProperties;
import ru.yandex.practicum.kafka.telemetry.event.MotionSensorEventAvro;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class KafkaEventProducerTest {
    private static final String SENSORS_TOPIC = "telemetry.sensors.v1";
    private static final String HUBS_TOPIC = "telemetry.hubs.v1";
    private static final String HUB_ID = "hub-1";
    private static final int PARTITION = 1;
    private static final long OFFSET = 42L;
    private static final String BROKER_ERROR = "Broker is down";

    @Mock
    private KafkaTemplate<String, SpecificRecordBase> kafkaTemplate;

    @Captor
    private ArgumentCaptor<ProducerRecord<String, SpecificRecordBase>> recordArgumentCaptor;

    private KafkaEventProducer kafkaEventProducer;

    private SpecificRecordBase event;

    @BeforeEach
    void setUp() {
        kafkaEventProducer = new KafkaEventProducer(kafkaTemplate, createProperties(SENSORS_TOPIC, HUBS_TOPIC));
        event = createEvent();
    }

    @Test
    void testSendHubEventWithCorrectTopicAndKey() {
        mockSuccessSend();

        kafkaEventProducer.sendHubEvent(HUB_ID, Instant.now(), event);

        verify(kafkaTemplate).send(recordArgumentCaptor.capture());
        assertRecord(recordArgumentCaptor.getValue(), HUBS_TOPIC, event);
        verifyNoMoreInteractions(kafkaTemplate);
    }

    @Test
    void testSendSensorEventWithCorrectTopicAndKey() {
        mockSuccessSend();

        kafkaEventProducer.sendSensorEvent(HUB_ID, Instant.now(), event);

        verify(kafkaTemplate).send(recordArgumentCaptor.capture());
        assertRecord(recordArgumentCaptor.getValue(), SENSORS_TOPIC, event);
        verifyNoMoreInteractions(kafkaTemplate);
    }

    @Test
    void testSendWithCustomTopicsFromProperties() {
        mockSuccessSend();
        KafkaEventProducer producer = new KafkaEventProducer(kafkaTemplate,
                createProperties("s.custom.v1", "h.custom.v1"));

        producer.sendSensorEvent(HUB_ID, Instant.now(), event);
        producer.sendHubEvent(HUB_ID, Instant.now(), event);

        verify(kafkaTemplate, times(2)).send(recordArgumentCaptor.capture());
        List<ProducerRecord<String, SpecificRecordBase>> records = recordArgumentCaptor.getAllValues();

        assertRecord(records.get(0), "s.custom.v1", event);
        assertRecord(records.get(1), "h.custom.v1", event);
        verifyNoMoreInteractions(kafkaTemplate);
    }

    @Test
    void testSendWithSuccessLogsDebug() {
        ListAppender<ILoggingEvent> appender = attachAppender(Level.DEBUG);
        try {
            mockSuccessSend();

            kafkaEventProducer.sendHubEvent(HUB_ID, Instant.now(), event);

            assertThat(appender.list)
                    .anyMatch(entry -> entry.getLevel() == Level.DEBUG
                            && entry.getFormattedMessage().contains(HUBS_TOPIC)
                            && entry.getFormattedMessage().contains(String.valueOf(OFFSET)));
        } finally {
            detachAppender(appender);
        }
    }

    @Test
    void testSendWithBrokerErrorDoesNotThrow() {
        when(kafkaTemplate.send(anyProducerRecord()))
                .thenReturn(CompletableFuture.failedFuture(new RuntimeException(BROKER_ERROR)));

        assertThatCode(() -> kafkaEventProducer.sendHubEvent(HUB_ID, Instant.now(), event))
                .doesNotThrowAnyException();

        verify(kafkaTemplate).send(recordArgumentCaptor.capture());
        assertRecord(recordArgumentCaptor.getValue(), HUBS_TOPIC, event);
    }

    @Test
    void testSendWithBrokerErrorLogsError() {
        ListAppender<ILoggingEvent> appender = attachAppender(Level.ERROR);
        try {
            when(kafkaTemplate.send(anyProducerRecord()))
                    .thenReturn(CompletableFuture.failedFuture(new RuntimeException(BROKER_ERROR)));

            kafkaEventProducer.sendHubEvent(HUB_ID, Instant.now(), event);

            assertThat(appender.list)
                    .anyMatch(entry -> entry.getLevel() == Level.ERROR
                            && entry.getFormattedMessage().contains(HUBS_TOPIC)
                            && entry.getFormattedMessage().contains(BROKER_ERROR));
        } finally {
            detachAppender(appender);
        }
    }

    @Test
    void testSendWithSerializationErrorThrowsSynchronously() {
        when(kafkaTemplate.send(anyProducerRecord()))
                .thenThrow(new SerializationException("Serialization error"));

        assertThatThrownBy(() -> kafkaEventProducer.sendSensorEvent(HUB_ID, Instant.now(), event))
                .isInstanceOf(SerializationException.class);
    }

    private void assertRecord(ProducerRecord<String, SpecificRecordBase> record,
                              String expectedTopic,
                              SpecificRecordBase expectedValue) {
        assertThat(record.topic()).isEqualTo(expectedTopic);
        assertThat(record.partition()).isNull();
        assertThat(record.timestamp()).isNotNull();
        assertThat(record.key()).isEqualTo(HUB_ID);
        assertThat(record.value()).isEqualTo(expectedValue);
    }

    private void mockSuccessSend() {
        RecordMetadata metadata = mock(RecordMetadata.class);
        when(metadata.partition()).thenReturn(PARTITION);
        when(metadata.offset()).thenReturn(OFFSET);
        SendResult<String, SpecificRecordBase> result = new SendResult<>(null, metadata);
        when(kafkaTemplate.send(anyProducerRecord()))
                .thenReturn(CompletableFuture.completedFuture(result));
    }

    private ProducerRecord<String, SpecificRecordBase> anyProducerRecord() {
        return ArgumentMatchers.any();
    }

    private ListAppender<ILoggingEvent> attachAppender(Level level) {
        Logger logger = (Logger) LoggerFactory.getLogger(KafkaEventProducer.class);
        logger.setLevel(level);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        return appender;
    }

    private void detachAppender(ListAppender<ILoggingEvent> appender) {
        ((Logger) LoggerFactory.getLogger(KafkaEventProducer.class)).detachAppender(appender);
        appender.stop();
    }

    private CollectorKafkaProperties createProperties(String sensors, String hubs) {
        return new CollectorKafkaProperties(new CollectorKafkaProperties.Topics(sensors, hubs));
    }

    private SpecificRecordBase createEvent() {
        return MotionSensorEventAvro.newBuilder()
                .setLinkQuality(96)
                .setMotion(true)
                .setVoltage(88)
                .build();
    }
}