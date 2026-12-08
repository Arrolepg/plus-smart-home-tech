package ru.yandex.practicum.analyzer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;
import ru.yandex.practicum.analyzer.client.HubRouterClient;
import ru.yandex.practicum.analyzer.processor.HubEventProcessor;
import ru.yandex.practicum.analyzer.processor.SnapshotProcessor;
import ru.yandex.practicum.analyzer.repository.ActionRepository;
import ru.yandex.practicum.analyzer.repository.ConditionRepository;
import ru.yandex.practicum.analyzer.repository.ScenarioRepository;
import ru.yandex.practicum.analyzer.repository.SensorRepository;

@SpringBootTest
@ActiveProfiles({"test-database", "test-kafka"})
@EmbeddedKafka(partitions = 1, topics = {"telemetry.hubs.v1", "telemetry.snapshots.v1"})
public abstract class AbstractIntegrationTest {
    protected static final String HUB_ID = "hub-1";
    protected static final String SENSOR_ID = "sensor-1";
    protected static final String ACTION_SENSOR_ID = "action-sensor-1";
    protected static final String SCENARIO_NAME = "test-scenario";

    @Autowired
    protected KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    protected SensorRepository sensorRepository;

    @Autowired
    protected ScenarioRepository scenarioRepository;

    @Autowired
    protected ActionRepository actionRepository;

    @Autowired
    protected ConditionRepository conditionRepository;

    @MockBean
    protected HubRouterClient hubRouterClient;

    @Autowired
    private HubEventProcessor hubEventProcessor;

    @Autowired
    private SnapshotProcessor snapshotProcessor;

    private Thread hubThread;

    private Thread snapshotThread;

    @BeforeEach
    void startProcessors() {
        hubThread = new Thread(hubEventProcessor, "test-hub-processor");
        hubThread.start();

        snapshotThread = new Thread(snapshotProcessor::start, "test-snapshot-processor");
        snapshotThread.start();
    }

    @AfterEach
    void stopProcessors() throws InterruptedException {
        hubEventProcessor.shutdown();
        snapshotProcessor.shutdown();

        hubThread.join(1000);
        snapshotThread.join(1000);

        scenarioRepository.deleteAll();
        sensorRepository.deleteAll();
        actionRepository.deleteAll();
        conditionRepository.deleteAll();
    }
}