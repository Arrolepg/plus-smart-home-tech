package ru.yandex.practicum.collector.service;

import ru.yandex.practicum.collector.dto.hub.abstrct.HubEvent;
import ru.yandex.practicum.collector.dto.sensor.abstrct.SensorEvent;

public interface CollectorService {
    void collectSensorEvent(SensorEvent sensorEvent);

    void collectHubEvent(HubEvent hubEvent);
}
