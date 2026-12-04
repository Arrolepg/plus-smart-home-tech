package ru.yandex.practicum.kafka.deserializer;

import org.apache.avro.io.BinaryEncoder;
import org.apache.avro.io.EncoderFactory;
import org.apache.avro.specific.SpecificDatumWriter;
import org.apache.avro.specific.SpecificRecordBase;
import org.apache.kafka.common.errors.SerializationException;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.kafka.telemetry.event.MotionSensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SwitchSensorEventAvro;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertAll;

public class SensorEventDeserializerTest {
    private static final String TOPIC = "telemetry.sensors.v1";
    private static final String HUB_ID = "hub-1";
    private static final String SENSOR_ID = "sensor-1";
    private static final Instant TIMESTAMP = Instant.parse("2026-11-22T10:00:00.000Z");

    private final SensorEventDeserializer deserializer = new SensorEventDeserializer();

    @Test
    void testDeserializeWithMotionSensor() throws Exception {
        SensorEventAvro event = createMotionSensorEvent();

        SensorEventAvro decoded = deserializer.deserialize(TOPIC, encode(event));

        MotionSensorEventAvro payload = (MotionSensorEventAvro) decoded.getPayload();
        assertAll(
                () -> assertThat(decoded).isEqualTo(event),
                () -> assertThat(decoded.getId()).isEqualTo(SENSOR_ID),
                () -> assertThat(decoded.getHubId()).isEqualTo(HUB_ID),
                () -> assertThat(decoded.getTimestamp()).isEqualTo(TIMESTAMP),
                () -> assertThat(payload.getLinkQuality()).isEqualTo(96),
                () -> assertThat(payload.getMotion()).isTrue(),
                () -> assertThat(payload.getVoltage()).isEqualTo(88)
        );
    }

    @Test
    void testDeserializeWithSwitchSensor() throws Exception {
        SensorEventAvro event = createSwitchSensorEvent();

        SensorEventAvro decoded = deserializer.deserialize(TOPIC, encode(event));

        assertAll(
                () -> assertThat(decoded).isEqualTo(event),
                () -> assertThat(decoded.getPayload()).isInstanceOf(SwitchSensorEventAvro.class),
                () -> assertThat(((SwitchSensorEventAvro) decoded.getPayload()).getState()).isFalse()
        );
    }

    @Test
    void testDeserializeWithNullData() {
        assertThat(deserializer.deserialize(TOPIC, null)).isNull();
    }

    @Test
    void testDeserializeWithNullTopic() throws Exception {
        SensorEventAvro event = createMotionSensorEvent();

        SensorEventAvro decoded = deserializer.deserialize(null, encode(event));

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
        byte[] truncated = Arrays.copyOf(encode(createMotionSensorEvent()), 3);

        assertThatThrownBy(() -> deserializer.deserialize(TOPIC, truncated))
                .isInstanceOf(SerializationException.class)
                .hasMessageContaining(TOPIC)
                .hasCauseInstanceOf(IOException.class);
    }

    @Test
    void testDeserializeWithRepeatedCalls() throws Exception {
        byte[] bytes = encode(createMotionSensorEvent());

        SensorEventAvro first = deserializer.deserialize(TOPIC, bytes);
        SensorEventAvro second = deserializer.deserialize(TOPIC, bytes);

        assertAll(
                () -> assertThat(second).isEqualTo(first),
                () -> assertThat(second).isNotSameAs(first)
        );
    }

    @Test
    void testDeserializeWithConcurrentCalls() throws Exception {
        SensorEventAvro event = createMotionSensorEvent();
        byte[] bytes = encode(event);
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            List<Future<SensorEventAvro>> futures = new ArrayList<>();
            for (int i = 0; i < 200; i++) {
                futures.add(executor.submit(() -> deserializer.deserialize(TOPIC, bytes)));
            }
            for (Future<SensorEventAvro> future : futures) {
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

    private SensorEventAvro createMotionSensorEvent() {
        return SensorEventAvro.newBuilder()
                .setId(SENSOR_ID)
                .setHubId(HUB_ID)
                .setTimestamp(TIMESTAMP)
                .setPayload(MotionSensorEventAvro.newBuilder()
                        .setLinkQuality(96)
                        .setMotion(true)
                        .setVoltage(88)
                        .build())
                .build();
    }

    private SensorEventAvro createSwitchSensorEvent() {
        return SensorEventAvro.newBuilder()
                .setId(SENSOR_ID)
                .setHubId(HUB_ID)
                .setTimestamp(TIMESTAMP)
                .setPayload(SwitchSensorEventAvro.newBuilder()
                        .setState(false)
                        .build())
                .build();
    }
}