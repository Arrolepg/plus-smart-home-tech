package ru.yandex.practicum.kafka.deserializer;

import org.apache.avro.io.BinaryEncoder;
import org.apache.avro.io.EncoderFactory;
import org.apache.avro.specific.SpecificDatumWriter;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.common.errors.SerializationException;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.kafka.telemetry.event.ActionTypeAvro;
import ru.yandex.practicum.kafka.telemetry.event.DeviceActionAvro;
import ru.yandex.practicum.kafka.telemetry.event.DeviceAddedEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.DeviceTypeAvro;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.ScenarioAddedEventAvro;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

public class BaseAvroDeserializerTest {
    private static final String TOPIC = "telemetry.hubs.v1";
    private static final String HUB_ID = "hub-1";
    private static final String DEVICE_ID = "device-1";
    private static final Instant TIMESTAMP = Instant.parse("2026-11-22T10:00:00.000Z");

    private final BaseAvroDeserializer<HubEventAvro> deserializer = new HubEventDeserializer();

    @Test
    void testDeserializeWithHubEvent() throws Exception {
        HubEventAvro event = createHubEventAvro();

        HubEventAvro decoded = deserializer.deserialize(TOPIC, encode(event));

        DeviceAddedEventAvro payload = (DeviceAddedEventAvro) decoded.getPayload();
        assertAll(
                () -> assertThat(decoded).isEqualTo(event),
                () -> assertThat(decoded.getHubId()).isEqualTo(HUB_ID),
                () -> assertThat(decoded.getTimestamp()).isEqualTo(TIMESTAMP),
                () -> assertThat(payload.getId()).isEqualTo(DEVICE_ID),
                () -> assertThat(payload.getType()).isEqualTo(DeviceTypeAvro.MOTION_SENSOR)
        );
    }

    @Test
    void testDeserializeWithNullData() {
        assertThat(deserializer.deserialize(TOPIC, null)).isNull();
    }

    @Test
    void testDeserializeWithNullTopic() throws Exception {
        HubEventAvro event = createHubEventAvro();

        HubEventAvro decoded = deserializer.deserialize(null, encode(event));

        assertThat(decoded).isEqualTo(event);
    }

    @Test
    void testDeserializeWithEmptyData() {
        assertThatThrownBy(() -> deserializer.deserialize(TOPIC, new byte[0]))
                .isInstanceOf(SerializationException.class)
                .hasMessageContaining(TOPIC);
    }

    @Test
    void testDeserializeWithTruncatedData() throws Exception {
        byte[] truncated = Arrays.copyOf(encode(createHubEventAvro()), 3);

        assertThatThrownBy(() -> deserializer.deserialize(TOPIC, truncated))
                .isInstanceOf(SerializationException.class)
                .hasMessageContaining(TOPIC)
                .hasCauseInstanceOf(IOException.class);
    }

    @Test
    void testDeserializeWithNullField() throws Exception {
        DeviceActionAvro action = DeviceActionAvro.newBuilder()
                .setSensorId("sensor-1")
                .setType(ActionTypeAvro.ACTIVATE)
                .setValue(null)
                .build();
        ScenarioAddedEventAvro scenarioAdded = ScenarioAddedEventAvro.newBuilder()
                .setName("test-scenario")
                .setConditions(List.of())
                .setActions(List.of(action))
                .build();
        HubEventAvro event = HubEventAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(TIMESTAMP)
                .setPayload(scenarioAdded)
                .build();

        HubEventAvro decoded = deserializer.deserialize(TOPIC, encode(event));

        ScenarioAddedEventAvro decodedPayload = (ScenarioAddedEventAvro) decoded.getPayload();
        DeviceActionAvro decodedAction = decodedPayload.getActions().getFirst();
        assertAll(
                () -> assertThat(decoded).isEqualTo(event),
                () -> assertThat(decodedAction.getValue()).isNull()
        );
    }

    @Test
    void testDeserializeWithRepeatedCalls() throws Exception {
        byte[] bytes = encode(createHubEventAvro());

        HubEventAvro first = deserializer.deserialize(TOPIC, bytes);
        HubEventAvro second = deserializer.deserialize(TOPIC, bytes);

        assertAll(
                () -> assertThat(second).isEqualTo(first),
                () -> assertThat(second).isNotSameAs(first)
        );
    }

    @Test
    void testDeserializeWithConcurrentCalls() throws Exception {
        HubEventAvro event = createHubEventAvro();
        byte[] bytes = encode(event);
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            List<Future<HubEventAvro>> futures = new ArrayList<>();
            for (int i = 0; i < 200; i++) {
                futures.add(executor.submit(() -> deserializer.deserialize(TOPIC, bytes)));
            }
            for (Future<HubEventAvro> future : futures) {
                assertThat(future.get(10, TimeUnit.SECONDS)).isEqualTo(event);
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void testConfigure() {
        assertThatCode(() -> deserializer.configure(Map.of(), false)).doesNotThrowAnyException();
    }

    @Test
    void testClose() {
        assertThatCode(deserializer::close).doesNotThrowAnyException();
    }

    private byte[] encode(SpecificRecordBase event) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        BinaryEncoder encoder = EncoderFactory.get().binaryEncoder(output, null);
        new SpecificDatumWriter<SpecificRecordBase>(event.getSchema()).write(event, encoder);
        encoder.flush();
        return output.toByteArray();
    }

    private HubEventAvro createHubEventAvro() {
        return HubEventAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(TIMESTAMP)
                .setPayload(DeviceAddedEventAvro.newBuilder()
                        .setId(DEVICE_ID)
                        .setType(DeviceTypeAvro.MOTION_SENSOR)
                        .build())
                .build();
    }

    static class HubEventDeserializer extends BaseAvroDeserializer<HubEventAvro> {

        HubEventDeserializer() {
            super(HubEventAvro.getClassSchema());
        }
    }
}