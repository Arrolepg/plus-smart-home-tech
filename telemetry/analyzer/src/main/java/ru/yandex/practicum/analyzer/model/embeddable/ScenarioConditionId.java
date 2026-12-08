package ru.yandex.practicum.analyzer.model.embeddable;

import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
@EqualsAndHashCode
public class ScenarioConditionId implements Serializable {
    private Long scenarioId;

    private String sensorId;

    private Long conditionId;
}
