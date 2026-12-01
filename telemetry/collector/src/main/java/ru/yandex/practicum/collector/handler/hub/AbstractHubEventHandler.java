package ru.yandex.practicum.collector.handler.hub;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import ru.yandex.practicum.collector.dto.hub.abstrct.HubEvent;
import ru.yandex.practicum.collector.mapper.CollectorMapper;
import ru.yandex.practicum.collector.service.CollectorService;
import ru.yandex.practicum.grpc.telemetry.event.HubEventProto;

import java.util.Set;
import java.util.stream.Collectors;

public abstract class AbstractHubEventHandler implements HubEventHandler {
    protected final CollectorService collectorService;
    protected final Validator validator;

    protected AbstractHubEventHandler(CollectorService collectorService, Validator validator) {
        this.collectorService = collectorService;
        this.validator = validator;
    }

    @Override
    public void handle(HubEventProto hubEventProto) {
        HubEvent hubEvent = CollectorMapper.toHubEvent(hubEventProto);
        validate(hubEvent);
        collectorService.collectHubEvent(hubEvent);
    }

    private void validate(HubEvent hubEvent) {
        Set<ConstraintViolation<HubEvent>> violations = validator.validate(hubEvent);

        if (!violations.isEmpty()) {
            String message = violations.stream()
                    .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                    .collect(Collectors.joining("; "));

            throw new ConstraintViolationException(message, violations);
        }
    }
}
