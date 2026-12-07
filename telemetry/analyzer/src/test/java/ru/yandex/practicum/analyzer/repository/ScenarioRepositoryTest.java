package ru.yandex.practicum.analyzer.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ru.yandex.practicum.analyzer.AbstractRepositoryTest;
import ru.yandex.practicum.analyzer.model.Scenario;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

public class ScenarioRepositoryTest extends AbstractRepositoryTest {
    private static final String HUB_ID = "hub-1";
    private static final String OTHER_HUB_ID = "hub-2";
    private static final String SCENARIO_NAME_1 = "Evening Light";
    private static final String SCENARIO_NAME_2 = "Morning Light";

    @Autowired
    private ScenarioRepository scenarioRepository;

    @Test
    void testFindByHubId() {
        scenarioRepository.save(new Scenario(null, HUB_ID, SCENARIO_NAME_1, null, null));
        scenarioRepository.save(new Scenario(null, HUB_ID, SCENARIO_NAME_2, null, null));
        scenarioRepository.save(new Scenario(null, OTHER_HUB_ID, "Other", null, null));

        List<Scenario> scenarios = scenarioRepository.findByHubId(HUB_ID);

        assertThat(scenarios).hasSize(2)
                .extracting(Scenario::getName)
                .containsExactlyInAnyOrder(SCENARIO_NAME_1, SCENARIO_NAME_2);
    }

    @Test
    void testFindByHubIdAndName() {
        scenarioRepository.save(new Scenario(null, HUB_ID, SCENARIO_NAME_1, null, null));
        scenarioRepository.save(new Scenario(null, HUB_ID, SCENARIO_NAME_2, null, null));

        Optional<Scenario> scenario = scenarioRepository.findByHubIdAndName(HUB_ID, SCENARIO_NAME_1);

        assertThat(scenario).isPresent();
        assertThat(scenario.get().getHubId()).isEqualTo(HUB_ID);
        assertThat(scenario.get().getName()).isEqualTo(SCENARIO_NAME_1);
    }
}
