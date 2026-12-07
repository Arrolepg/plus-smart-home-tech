package ru.yandex.practicum.analyzer.handler.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.avro.specific.SpecificRecord;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.analyzer.handler.HubEventHandler;
import ru.yandex.practicum.analyzer.mapper.HubEventMapper;
import ru.yandex.practicum.analyzer.model.Action;
import ru.yandex.practicum.analyzer.model.Condition;
import ru.yandex.practicum.analyzer.model.Scenario;
import ru.yandex.practicum.analyzer.model.Sensor;
import ru.yandex.practicum.analyzer.repository.ActionRepository;
import ru.yandex.practicum.analyzer.repository.ConditionRepository;
import ru.yandex.practicum.analyzer.repository.ScenarioRepository;
import ru.yandex.practicum.analyzer.repository.SensorRepository;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.ScenarioAddedEventAvro;

import java.util.HashSet;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class ScenarioAddedEventHandler implements HubEventHandler {
    private final SensorRepository sensorRepository;
    private final ScenarioRepository scenarioRepository;
    private final ConditionRepository conditionRepository;
    private final ActionRepository actionRepository;

    @Override
    public Class<? extends SpecificRecord> getPayloadType() {
        return ScenarioAddedEventAvro.class;
    }

    @Override
    @Transactional
    public void handle(HubEventAvro hubEventAvro) {
        ScenarioAddedEventAvro payload = (ScenarioAddedEventAvro) hubEventAvro.getPayload();

        Set<String> sensorIds = new HashSet<>();
        payload.getConditions()
                .forEach(condition -> sensorIds.add(condition.getSensorId()));
        payload.getActions()
                .forEach(action -> sensorIds.add(action.getSensorId()));

        if (!sensorRepository.existsByIdInAndHubId(sensorIds, hubEventAvro.getHubId())) {
            log.warn("Few sensors from scenario with name = {} dont belong to hub with id {}",
                    payload.getName(), hubEventAvro.getHubId());

            return;
        }

        Scenario scenario = scenarioRepository.findByHubIdAndName(hubEventAvro.getHubId(), payload.getName())
                .orElseGet(
                        () -> HubEventMapper.toScenario(hubEventAvro.getHubId(), payload.getName())
                );
        scenario.getConditions().clear();
        scenario.getActions().clear();

        Scenario savedScenario = scenarioRepository.save(scenario);

        applyConditions(savedScenario, payload);
        applyActions(savedScenario, payload);

        scenarioRepository.save(savedScenario);
    }

    private void applyConditions(Scenario scenario, ScenarioAddedEventAvro payload) {
        payload.getConditions()
                .forEach(
                        conditionAvro -> {
                            Condition condition = conditionRepository.save(HubEventMapper.toCondition(conditionAvro));

                            Sensor sensor = sensorRepository.getReferenceById(conditionAvro.getSensorId());

                            scenario.getConditions().add(HubEventMapper.toScenarioCondition(scenario, sensor,
                                    condition));
                        }
                );
    }

    private void applyActions(Scenario scenario, ScenarioAddedEventAvro payload) {
        payload.getActions()
                .forEach(
                        actionAvro -> {
                            Action action = actionRepository.save(HubEventMapper.toAction(actionAvro));

                            Sensor sensor = sensorRepository.getReferenceById(actionAvro.getSensorId());

                            scenario.getActions().add(HubEventMapper.toScenarioAction(scenario, sensor, action));
                        }
                );
    }
}
