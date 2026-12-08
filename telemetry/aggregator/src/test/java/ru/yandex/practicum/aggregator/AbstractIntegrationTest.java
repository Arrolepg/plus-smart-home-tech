package ru.yandex.practicum.aggregator;

import org.apache.avro.io.DecoderFactory;
import org.apache.avro.specific.SpecificDatumReader;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.RecordsToDelete;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;
import ru.yandex.practicum.aggregator.kafka.properties.AggregatorKafkaProperties;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@EmbeddedKafka(
        kraft = true,
        partitions = 3,
        topics = {"telemetry.sensors.v1", "telemetry.snapshots.v1"}
)
public abstract class AbstractIntegrationTest {
    protected static final String SENSORS_TOPIC = "telemetry.sensors.v1";
    protected static final String SNAPSHOTS_TOPIC = "telemetry.snapshots.v1";
    protected static final String HUB_ID = "hub-1";
    protected static final String OTHER_HUB_ID = "hub-2";
    protected static final String SENSOR_ID = "sensor-1";
    protected static final String OTHER_SENSOR_ID = "sensor-2";

    @Autowired
    protected AggregatorKafkaProperties kafkaProperties;

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    private AdminClient adminClient;
    private KafkaConsumer<String, byte[]> consumer;

    @BeforeEach
    void setUpKafka() {
        adminClient = AdminClient.create(Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers
        ));
        consumer = new KafkaConsumer<>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers,
                ConsumerConfig.GROUP_ID_CONFIG, "aggregator-test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class,
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class
        ));
        consumer.subscribe(List.of(sensorsTopic(), snapshotsTopic()));
    }

    @AfterEach
    void cleanKafka() {
        try {
            Map<TopicPartition, RecordsToDelete> recordsToDelete = new HashMap<>();
            for (String topic : List.of(sensorsTopic(), snapshotsTopic())) {
                consumer.partitionsFor(topic).forEach(info -> recordsToDelete.put(
                        new TopicPartition(topic, info.partition()),
                        RecordsToDelete.beforeOffset(-1)
                ));
            }
            adminClient.deleteRecords(recordsToDelete).all().get();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to clean Kafka topics", e);
        } finally {
            consumer.close();
            adminClient.close();
        }
    }

    protected String sensorsTopic() {
        return kafkaProperties.topics().sensors();
    }

    protected String snapshotsTopic() {
        return kafkaProperties.topics().snapshots();
    }

    protected ConsumerRecord<String, byte[]> readSingle(String topic) {
        return readRecords(topic, 1).getFirst();
    }

    protected List<ConsumerRecord<String, byte[]>> readRecords(String topic, int expected) {
        List<ConsumerRecord<String, byte[]>> records = new ArrayList<>();
        long deadline = System.currentTimeMillis() + 20_000;
        while (records.size() < expected && System.currentTimeMillis() < deadline) {
            consumer.poll(Duration.ofMillis(300)).forEach(record -> {
                if (record.topic().equals(topic)) {
                    records.add(record);
                }
            });
        }
        assertThat(records).hasSizeGreaterThanOrEqualTo(expected);
        return records;
    }

    protected void assertNoRecords(String topic) {
        long deadline = System.currentTimeMillis() + 2_000;
        List<ConsumerRecord<String, byte[]>> records = new ArrayList<>();
        while (System.currentTimeMillis() < deadline) {
            consumer.poll(Duration.ofMillis(300)).forEach(record -> {
                if (record.topic().equals(topic)) {
                    records.add(record);
                }
            });
        }
        assertThat(records).isEmpty();
    }

    protected <T extends SpecificRecordBase> T decode(byte[] value, Class<T> type) {
        try {
            return new SpecificDatumReader<>(type)
                    .read(null, DecoderFactory.get().binaryDecoder(value, null));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to decode Avro record", e);
        }
    }
}