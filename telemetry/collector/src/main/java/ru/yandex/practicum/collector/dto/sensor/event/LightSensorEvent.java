package ru.yandex.practicum.collector.dto.sensor.event;

import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import ru.yandex.practicum.collector.dto.sensor.abstrct.SensorEvent;
import ru.yandex.practicum.collector.dto.sensor.type.SensorEventType;

@Getter
@Setter
@ToString(callSuper = true)
public class LightSensorEvent extends SensorEvent {
    @Min(value = 0, message = "Min value of link quality - 0")
    private Integer linkQuality;

    @Min(value = 0, message = "Min value of luminosity - 0")
    private Integer luminosity;

    @Override
    public SensorEventType getType() {
        return SensorEventType.LIGHT_SENSOR_EVENT;
    }
}
