package ru.yandex.practicum.collector.dto.sensor.event;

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
public class TemperatureSensorEvent extends SensorEvent {
    @NotNull(message = "The temperature in C field must be specified")
    @Min(value = -273, message = "Min value of temperature in C - -273")
    private Integer temperatureC;

    @NotNull(message = "The temperature in F field must be specified")
    @Min(value = -459, message = "Min value of temperature in F - -459")
    private Integer temperatureF;

    @Override
    public SensorEventType getType() {
        return SensorEventType.TEMPERATURE_SENSOR_EVENT;
    }
}
