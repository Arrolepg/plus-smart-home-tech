package ru.yandex.practicum.collector.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.collector.dto.hub.abstrct.HubEvent;
import ru.yandex.practicum.collector.dto.sensor.abstrct.SensorEvent;
import ru.yandex.practicum.collector.kafka.producer.KafkaEventProducer;
import ru.yandex.practicum.collector.mapper.CollectorMapper;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;

@Service
@RequiredArgsConstructor
public class CollectorServiceImpl implements CollectorService {
    private final KafkaEventProducer kafkaEventProducer;

    @Override
    public void collectSensorEvent(SensorEvent sensorEvent) {
        SensorEventAvro sensorEventAvro = CollectorMapper.toSensorEventAvro(sensorEvent);
        kafkaEventProducer.sendSensorEvent(sensorEvent.getHubId(), sensorEvent.getTimestamp(), sensorEventAvro);
    }

    @Override
    public void collectHubEvent(HubEvent hubEvent) {
        HubEventAvro hubEventAvro = CollectorMapper.toHubEventAvro(hubEvent);
        kafkaEventProducer.sendHubEvent(hubEventAvro.getHubId(), hubEvent.getTimestamp(), hubEventAvro);
    }
}
