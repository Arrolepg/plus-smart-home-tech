package ru.yandex.practicum.kafka.deserializer;

import org.apache.avro.io.BinaryEncoder;
import org.apache.avro.io.EncoderFactory;
import org.apache.avro.specific.SpecificDatumWriter;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.common.errors.SerializationException;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.kafka.telemetry.event.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertAll;

public class HubEventDeserializerTest {
    private static final String TOPIC = "telemetry.hubs.v1";
    private static final String HUB_ID = "hub-1";
    private static final Instant TIMESTAMP = Instant.parse("2026-11-22T10:00:00.000Z");

    private final HubEventDeserializer deserializer = new HubEventDeserializer();

    @Test
    void testDeserializeWithDeviceAddedEvent() throws Exception {
        HubEventAvro event = createDeviceAddedEvent();
        HubEventAvro decoded = deserializer.deserialize(TOPIC, encode(event));
        DeviceAddedEventAvro payload = (DeviceAddedEventAvro) decoded.getPayload();

        assertAll(
                () -> assertThat(decoded).isEqualTo(event),
                () -> assertThat(decoded.getHubId()).isEqualTo(HUB_ID),
                () -> assertThat(decoded.getTimestamp()).isEqualTo(TIMESTAMP),
                () -> assertThat(payload.getId()).isEqualTo("sensor-1"),
                () -> assertThat(payload.getType()).isEqualTo(DeviceTypeAvro.MOTION_SENSOR)
        );
    }

    @Test
    void testDeserializeWithDeviceRemovedEvent() throws Exception {
        HubEventAvro event = HubEventAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(TIMESTAMP)
                .setPayload(DeviceRemovedEventAvro.newBuilder()
                        .setId("sensor-1")
                        .build())
                .build();

        HubEventAvro decoded = deserializer.deserialize(TOPIC, encode(event));

        assertAll(
                () -> assertThat(decoded).isEqualTo(event),
                () -> assertThat(decoded.getPayload()).isInstanceOf(DeviceRemovedEventAvro.class),
                () -> assertThat(((DeviceRemovedEventAvro) decoded.getPayload()).getId()).isEqualTo("sensor-1")
        );
    }

    @Test
    void testDeserializeWithScenarioAddedEvent() throws Exception {
        HubEventAvro event = createScenarioAddedEvent();
        HubEventAvro decoded = deserializer.deserialize(TOPIC, encode(event));
        ScenarioAddedEventAvro payload = (ScenarioAddedEventAvro) decoded.getPayload();

        assertAll(
                () -> assertThat(decoded).isEqualTo(event),
                () -> assertThat(payload.getName()).isEqualTo("night-mode"),
                () -> assertThat(payload.getConditions()).hasSize(1),
                () -> assertThat(payload.getActions()).hasSize(1),
                () -> assertThat(payload.getConditions().getFirst().getSensorId()).isEqualTo("sensor-1"),
                () -> assertThat(payload.getConditions().getFirst().getType()).isEqualTo(ConditionTypeAvro.MOTION),
                () -> assertThat(payload.getConditions().getFirst().getOperation()).isEqualTo(ConditionOperationAvro.EQUALS),
                () -> assertThat(payload.getConditions().getFirst().getValue()).isEqualTo(true),
                () -> assertThat(payload.getActions().getFirst().getSensorId()).isEqualTo("switch-1"),
                () -> assertThat(payload.getActions().getFirst().getType()).isEqualTo(ActionTypeAvro.ACTIVATE)
        );
    }

    @Test
    void testDeserializeWithScenarioRemovedEvent() throws Exception {
        HubEventAvro event = HubEventAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(TIMESTAMP)
                .setPayload(ScenarioRemovedEventAvro.newBuilder()
                        .setName("night-mode")
                        .build())
                .build();

        HubEventAvro decoded = deserializer.deserialize(TOPIC, encode(event));

        assertAll(
                () -> assertThat(decoded).isEqualTo(event),
                () -> assertThat(decoded.getPayload()).isInstanceOf(ScenarioRemovedEventAvro.class),
                () -> assertThat(((ScenarioRemovedEventAvro) decoded.getPayload()).getName()).isEqualTo("night-mode")
        );
    }

    @Test
    void testDeserializeWithNullData() {
        assertThat(deserializer.deserialize(TOPIC, null)).isNull();
    }

    @Test
    void testDeserializeWithNullTopic() throws Exception {
        HubEventAvro event = createDeviceAddedEvent();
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
        byte[] truncated = Arrays.copyOf(encode(createDeviceAddedEvent()), 3);
        assertThatThrownBy(() -> deserializer.deserialize(TOPIC, truncated))
                .isInstanceOf(SerializationException.class)
                .hasMessageContaining(TOPIC)
                .hasCauseInstanceOf(IOException.class);
    }

    @Test
    void testDeserializeWithRepeatedCalls() throws Exception {
        byte[] bytes = encode(createDeviceAddedEvent());
        HubEventAvro first = deserializer.deserialize(TOPIC, bytes);
        HubEventAvro second = deserializer.deserialize(TOPIC, bytes);
        assertAll(
                () -> assertThat(second).isEqualTo(first),
                () -> assertThat(second).isNotSameAs(first)
        );
    }

    @Test
    void testDeserializeWithConcurrentCalls() throws Exception {
        HubEventAvro event = createScenarioAddedEvent();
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

    private HubEventAvro createDeviceAddedEvent() {
        return HubEventAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(TIMESTAMP)
                .setPayload(DeviceAddedEventAvro.newBuilder()
                        .setId("sensor-1")
                        .setType(DeviceTypeAvro.MOTION_SENSOR)
                        .build())
                .build();
    }

    private HubEventAvro createScenarioAddedEvent() {
        ScenarioConditionAvro condition = ScenarioConditionAvro.newBuilder()
                .setSensorId("sensor-1")
                .setType(ConditionTypeAvro.MOTION)
                .setOperation(ConditionOperationAvro.EQUALS)
                .setValue(true)
                .build();

        DeviceActionAvro action = DeviceActionAvro.newBuilder()
                .setSensorId("switch-1")
                .setType(ActionTypeAvro.ACTIVATE)
                .build();

        return HubEventAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(TIMESTAMP)
                .setPayload(ScenarioAddedEventAvro.newBuilder()
                        .setName("night-mode")
                        .setConditions(Collections.singletonList(condition))
                        .setActions(Collections.singletonList(action))
                        .build())
                .build();
    }
}
