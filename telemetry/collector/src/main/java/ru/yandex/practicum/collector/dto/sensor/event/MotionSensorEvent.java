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
public class MotionSensorEvent extends SensorEvent {
    @NotNull(message = "The link quality field must be specified")
    @Min(value = 0, message = "Min value of link quality - 0")
    private Integer linkQuality;

    @NotNull(message = "The motion field must be specified")
    private Boolean motion;

    @NotNull(message = "The voltage field must be specified")
    @Min(value = 0, message = "Min value of voltage - 0")
    private Integer voltage;

    @Override
    public SensorEventType getType() {
        return SensorEventType.MOTION_SENSOR_EVENT;
    }
}
