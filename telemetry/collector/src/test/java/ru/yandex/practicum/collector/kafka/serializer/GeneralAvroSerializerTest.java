package ru.yandex.practicum.collector.kafka.serializer;

import org.apache.avro.io.DecoderFactory;
import org.apache.avro.specific.SpecificDatumReader;
import org.apache.avro.specific.SpecificRecordBase;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.kafka.telemetry.event.*;
import ru.yandex.practicum.kafka.telemetry.event.MotionSensorEventAvro;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.junit.jupiter.api.Assertions.assertAll;

public class GeneralAvroSerializerTest {
    private static final String TOPIC = "telemetry.hubs.v1";
    private static final String HUB_ID = "hub-1";
    private static final String DEVICE_ID = "device-1";
    private static final Instant TIMESTAMP = Instant.parse("2026-11-22T10:00:00.000Z");

    private final GeneralAvroSerializer serializer = new GeneralAvroSerializer();

    @Test
    void testSerializeWithHubEvent() throws Exception {
        HubEventAvro event = createHubEventAvro();

        byte[] bytes = serializer.serialize(TOPIC, event);
        HubEventAvro decoded = decode(bytes, HubEventAvro.class);

        assertAll(
                () -> assertThat(bytes).isNotEmpty(),
                () -> assertThat(decoded).isEqualTo(event),
                () -> assertThat(decoded.getHubId()).isEqualTo(HUB_ID),
                () -> assertThat(decoded.getPayload()).isInstanceOf(DeviceAddedEventAvro.class)
        );
    }

    @Test
    void testSerializeWithSensorEvent() throws Exception {
        SensorEventAvro event = createSensorEventAvro();

        byte[] bytes = serializer.serialize(TOPIC, event);
        SensorEventAvro decoded = decode(bytes, SensorEventAvro.class);

        assertAll(
                () -> assertThat(bytes).isNotEmpty(),
                () -> assertThat(decoded).isEqualTo(event),
                () -> assertThat(decoded.getPayload()).isInstanceOf(MotionSensorEventAvro.class)
        );
    }

    @Test
    void testSerializeWithNullRecord() {
        assertThat(serializer.serialize(TOPIC, null)).isNull();
    }

    @Test
    void testSerializeWithNullTopic() {
        assertThat(serializer.serialize(null, createHubEventAvro())).isNotEmpty();
    }

    @Test
    void testSerializeWithRepeatedCalls() {
        HubEventAvro event = createHubEventAvro();

        byte[] first = serializer.serialize(TOPIC, event);
        byte[] second = serializer.serialize(TOPIC, event);

        assertThat(second).isEqualTo(first);
    }

    @Test
    void testSerializeWithNullField() throws Exception {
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
                .setTimestamp(Instant.now())
                .setPayload(scenarioAdded)
                .build();

        byte[] bytes = serializer.serialize(TOPIC, event);
        HubEventAvro decoded = decode(bytes, HubEventAvro.class);
        ScenarioAddedEventAvro decodedPayload = (ScenarioAddedEventAvro) decoded.getPayload();
        DeviceActionAvro decodedAction = decodedPayload.getActions().getFirst();

        assertAll(
                () -> assertThat(bytes).isNotEmpty(),
                () -> assertThat(decodedAction.getValue()).isNull()
        );
    }


    @Test
    void testSerializeWithConcurrentCalls() throws Exception {
        HubEventAvro event = createHubEventAvro();
        byte[] expected = serializer.serialize(TOPIC, event);
        ExecutorService executor = Executors.newFixedThreadPool(8);

        try {
            List<Future<byte[]>> futures = new ArrayList<>();
            for (int i = 0; i < 200; i++) {
                futures.add(executor.submit(() -> serializer.serialize(TOPIC, event)));
            }
            for (Future<byte[]> future : futures) {
                assertThat(future.get(10, TimeUnit.SECONDS)).isEqualTo(expected);
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void testClose() {
        assertThatCode(serializer::close).doesNotThrowAnyException();
    }

    private <T extends SpecificRecordBase> T decode(byte[] bytes, Class<T> type) throws IOException {
        return new SpecificDatumReader<>(type)
                .read(null, DecoderFactory.get().binaryDecoder(bytes, null));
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

    private SensorEventAvro createSensorEventAvro() {
        return SensorEventAvro.newBuilder()
                .setId(DEVICE_ID)
                .setHubId(HUB_ID)
                .setTimestamp(TIMESTAMP)
                .setPayload(MotionSensorEventAvro.newBuilder()
                        .setLinkQuality(96)
                        .setMotion(true)
                        .setVoltage(88)
                        .build())
                .build();
    }
}