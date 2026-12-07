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
import java.util.HashMap;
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

public class SnapshotDeserializerTest {

    private static final String TOPIC = "telemetry.snapshots.v1";
    private static final String HUB_ID = "hub-1";
    private static final Instant TIMESTAMP = Instant.parse("2026-11-22T10:00:00.000Z");

    private final SnapshotDeserializer deserializer = new SnapshotDeserializer();

    @Test
    void testDeserializeWithMultipleSensors() throws Exception {
        SensorSnapshotAvro snapshot = createSnapshotWithMultipleSensors();
        SensorSnapshotAvro decoded = deserializer.deserialize(TOPIC, encode(snapshot));

        assertAll(
                () -> assertThat(decoded).isEqualTo(snapshot),
                () -> assertThat(decoded.getHubId()).isEqualTo(HUB_ID),
                () -> assertThat(decoded.getTimestamp()).isEqualTo(TIMESTAMP),
                () -> assertThat(decoded.getSensorState()).hasSize(2),
                () -> assertThat(decoded.getSensorState()).containsKeys("sensor-motion-1", "sensor-temp-1")
        );

        SensorStateAvro motionState = decoded.getSensorState().get("sensor-motion-1");
        MotionSensorEventAvro motionData = (MotionSensorEventAvro) motionState.getData();
        assertAll(
                () -> assertThat(motionState.getTimestamp()).isEqualTo(TIMESTAMP),
                () -> assertThat(motionData.getLinkQuality()).isEqualTo(96),
                () -> assertThat(motionData.getMotion()).isTrue(),
                () -> assertThat(motionData.getVoltage()).isEqualTo(88)
        );

        SensorStateAvro tempState = decoded.getSensorState().get("sensor-temp-1");
        TemperatureSensorEventAvro tempData = (TemperatureSensorEventAvro) tempState.getData();
        assertAll(
                () -> assertThat(tempData.getTemperatureC()).isEqualTo(22),
                () -> assertThat(tempData.getTemperatureF()).isEqualTo(71)
        );
    }

    @Test
    void testDeserializeWithClimateSensor() throws Exception {
        SensorStateAvro state = SensorStateAvro.newBuilder()
                .setTimestamp(TIMESTAMP)
                .setData(ClimateSensorEventAvro.newBuilder()
                        .setTemperatureC(23)
                        .setHumidity(55)
                        .setCo2Level(420)
                        .build())
                .build();

        SensorSnapshotAvro snapshot = SensorSnapshotAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(TIMESTAMP)
                .setSensorState(Collections.singletonMap("sensor-climate-1", state))
                .build();

        SensorSnapshotAvro decoded = deserializer.deserialize(TOPIC, encode(snapshot));
        ClimateSensorEventAvro data = (ClimateSensorEventAvro) decoded.getSensorState()
                .get("sensor-climate-1").getData();

        assertAll(
                () -> assertThat(decoded).isEqualTo(snapshot),
                () -> assertThat(data.getTemperatureC()).isEqualTo(23),
                () -> assertThat(data.getHumidity()).isEqualTo(55),
                () -> assertThat(data.getCo2Level()).isEqualTo(420)
        );
    }

    @Test
    void testDeserializeWithEmptySensorState() throws Exception {
        SensorSnapshotAvro snapshot = SensorSnapshotAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(TIMESTAMP)
                .setSensorState(Collections.emptyMap())
                .build();

        SensorSnapshotAvro decoded = deserializer.deserialize(TOPIC, encode(snapshot));

        assertAll(
                () -> assertThat(decoded).isEqualTo(snapshot),
                () -> assertThat(decoded.getSensorState()).isEmpty()
        );
    }

    @Test
    void testDeserializeWithNullData() {
        assertThat(deserializer.deserialize(TOPIC, null)).isNull();
    }

    @Test
    void testDeserializeWithNullTopic() throws Exception {
        SensorSnapshotAvro snapshot = createSnapshotWithMultipleSensors();
        SensorSnapshotAvro decoded = deserializer.deserialize(null, encode(snapshot));
        assertThat(decoded).isEqualTo(snapshot);
    }

    @Test
    void testDeserializeWithEmptyData() {
        assertThatThrownBy(() -> deserializer.deserialize(TOPIC, new byte[0]))
                .isInstanceOf(SerializationException.class)
                .hasMessageContaining(TOPIC);
    }

    @Test
    void testDeserializeWithTruncatedData() throws Exception {
        byte[] truncated = Arrays.copyOf(encode(createSnapshotWithMultipleSensors()), 3);
        assertThatThrownBy(() -> deserializer.deserialize(TOPIC, truncated))
                .isInstanceOf(SerializationException.class)
                .hasMessageContaining(TOPIC)
                .hasCauseInstanceOf(IOException.class);
    }

    @Test
    void testDeserializeWithRepeatedCalls() throws Exception {
        byte[] bytes = encode(createSnapshotWithMultipleSensors());
        SensorSnapshotAvro first = deserializer.deserialize(TOPIC, bytes);
        SensorSnapshotAvro second = deserializer.deserialize(TOPIC, bytes);
        assertAll(
                () -> assertThat(second).isEqualTo(first),
                () -> assertThat(second).isNotSameAs(first)
        );
    }

    @Test
    void testDeserializeWithConcurrentCalls() throws Exception {
        SensorSnapshotAvro snapshot = createSnapshotWithMultipleSensors();
        byte[] bytes = encode(snapshot);
        ExecutorService executor = Executors.newFixedThreadPool(8);
        try {
            List<Future<SensorSnapshotAvro>> futures = new ArrayList<>();
            for (int i = 0; i < 200; i++) {
                futures.add(executor.submit(() -> deserializer.deserialize(TOPIC, bytes)));
            }
            for (Future<SensorSnapshotAvro> future : futures) {
                assertThat(future.get(10, TimeUnit.SECONDS)).isEqualTo(snapshot);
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

    private SensorSnapshotAvro createSnapshotWithMultipleSensors() {
        SensorStateAvro motionState = SensorStateAvro.newBuilder()
                .setTimestamp(TIMESTAMP)
                .setData(MotionSensorEventAvro.newBuilder()
                        .setLinkQuality(96)
                        .setMotion(true)
                        .setVoltage(88)
                        .build())
                .build();

        SensorStateAvro tempState = SensorStateAvro.newBuilder()
                .setTimestamp(TIMESTAMP)
                .setData(TemperatureSensorEventAvro.newBuilder()
                        .setTemperatureC(22)
                        .setTemperatureF(71)
                        .build())
                .build();

        Map<String, SensorStateAvro> sensorState = new HashMap<>();
        sensorState.put("sensor-motion-1", motionState);
        sensorState.put("sensor-temp-1", tempState);

        return SensorSnapshotAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(TIMESTAMP)
                .setSensorState(sensorState)
                .build();
    }
}