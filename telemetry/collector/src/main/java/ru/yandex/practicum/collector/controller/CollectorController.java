package ru.yandex.practicum.collector.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.yandex.practicum.collector.dto.hub.abstrct.HubEvent;
import ru.yandex.practicum.collector.dto.sensor.abstrct.SensorEvent;
import ru.yandex.practicum.collector.service.CollectorService;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping(path = "/events")
public class CollectorController {
    private final CollectorService collectorService;

    @PostMapping("/sensors")
    public void collectSensor(@Valid @RequestBody SensorEvent sensorEvent) {
        log.info("Received request for collect sensor");
        log.debug("Sensor = {}", sensorEvent);

        collectorService.collectSensorEvent(sensorEvent);
    }

    @PostMapping("/hubs")
    public void collectHub(@Valid @RequestBody HubEvent hubEvent) {
        log.info("Received request for collect hub");
        log.debug("Hub = {}", hubEvent);

        collectorService.collectHubEvent(hubEvent);
    }
}
