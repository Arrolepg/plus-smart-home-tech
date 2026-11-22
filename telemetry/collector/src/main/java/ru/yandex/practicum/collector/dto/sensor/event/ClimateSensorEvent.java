package ru.yandex.practicum.collector.dto.sensor.event;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import ru.yandex.practicum.collector.dto.sensor.abstrct.SensorEvent;
import ru.yandex.practicum.collector.dto.sensor.type.SensorEventType;

@Getter
@Setter
@ToString(callSuper = true)
public class ClimateSensorEvent extends SensorEvent {
    @NotNull(message = "The temperature in C field must be specified")
    @Min(value = -273, message = "Min value of temperature in C - -273")
    private Integer temperatureC;

    @NotNull(message = "The humidity field must be specified")
    @Min(value = 0, message = "Min value of humidity - 0")
    @Max(value = 100, message = "Max value of humidity - 100")
    private Integer humidity;

    @NotNull(message = "The co2 level field must be specified")
    @Min(value = 0, message = "Min value of co2 level - 0")
    private Integer co2Level;

    @Override
    public SensorEventType getType() {
        return SensorEventType.CLIMATE_SENSOR_EVENT;
    }
}
