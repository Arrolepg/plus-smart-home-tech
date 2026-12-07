package ru.yandex.practicum.analyzer.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ru.yandex.practicum.analyzer.AbstractRepositoryTest;
import ru.yandex.practicum.analyzer.model.Sensor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class SensorRepositoryTest extends AbstractRepositoryTest {
    private static final String HUB_ID = "hub-1";
    private static final String SENSOR_ID_1 = "sensor-1";
    private static final String SENSOR_ID_2 = "sensor-2";

    @Autowired
    private SensorRepository sensorRepository;

    @Test
    void testExistsByIdInAndHubIdAllMatch() {
        sensorRepository.save(new Sensor(SENSOR_ID_1, HUB_ID));
        sensorRepository.save(new Sensor(SENSOR_ID_2, HUB_ID));

        boolean exists = sensorRepository.existsByIdInAndHubId(
                List.of(SENSOR_ID_1, SENSOR_ID_2), HUB_ID);

        assertThat(exists).isTrue();
    }
}
