package ru.yandex.practicum.analyzer.service.snapshot;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.analyzer.client.HubRouterClient;
import ru.yandex.practicum.analyzer.mapper.ActionRequestMapper;
import ru.yandex.practicum.analyzer.mapper.SensorValueExtractor;
import ru.yandex.practicum.analyzer.model.Condition;
import ru.yandex.practicum.analyzer.model.Scenario;
import ru.yandex.practicum.analyzer.repository.ScenarioRepository;
import ru.yandex.practicum.grpc.telemetry.event.DeviceActionRequest;
import ru.yandex.practicum.kafka.telemetry.event.SensorSnapshotAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorStateAvro;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SnapshotAnalyzerServiceImpl implements SnapshotAnalyzerService {
    private final ScenarioRepository scenarioRepository;
    private final HubRouterClient hubRouterClient;

    @Override
    @Transactional(readOnly = true)
    public void analyze(SensorSnapshotAvro sensorSnapshotAvro) {
        List<Scenario> scenarios = scenarioRepository.findByHubId(sensorSnapshotAvro.getHubId());

        log.info("Analyzing snapshot for hub with id = {}. Found {} scenarios",
                sensorSnapshotAvro.getHubId(), scenarios.size());

        scenarios.stream()
                .filter(scenario -> checkScenario(scenario, sensorSnapshotAvro))
                .forEach(this::executeAction);
    }

    private boolean checkScenario(Scenario scenario, SensorSnapshotAvro sensorSnapshotAvro) {
        return scenario.getConditions().stream()
                .allMatch(
                        scenarioCondition -> {
                            SensorStateAvro state = sensorSnapshotAvro.getSensorState()
                                    .get(scenarioCondition.getSensor().getId());
                            if (state == null) {
                                return false;
                            }

                            Integer value = SensorValueExtractor.extractSensorValue(
                                    scenarioCondition.getCondition().getType(), state.getData());

                            return checkCondition(scenarioCondition.getCondition(), value);
                        }
                );
    }

    private boolean checkCondition(Condition condition, Integer value) {
        if (value == null || condition.getValue() == null) {
            return false;
        }

        return switch (condition.getOperation()) {
            case EQUALS -> value.equals(condition.getValue());
            case LOWER_THAN -> value < condition.getValue();
            case GREATER_THAN -> value > condition.getValue();
        };
    }

    private void executeAction(Scenario scenario) {
        log.info("Executing action for scenario with name = {} for hub with id = {}",
                scenario.getName(), scenario.getHubId());

        scenario.getActions()
                .forEach(
                        scenarioAction -> {
                            DeviceActionRequest deviceActionRequest = ActionRequestMapper.toDeviceActionRequest(
                                    scenario, scenarioAction);

                            hubRouterClient.sendDeviceAction(deviceActionRequest);
                        }
                );
    }
}
