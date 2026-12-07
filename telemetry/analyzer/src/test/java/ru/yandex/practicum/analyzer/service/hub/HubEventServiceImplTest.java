package ru.yandex.practicum.analyzer.service.hub;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.yandex.practicum.analyzer.handler.HubEventHandler;
import ru.yandex.practicum.kafka.telemetry.event.DeviceAddedEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.DeviceTypeAvro;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;

import java.time.Instant;
import java.util.Set;

import static org.mockito.Mockito.*;

public class HubEventServiceImplTest {
    private static final String HUB_ID = "hub-1";
    private static final String SENSOR_ID = "sensor-1";

    private HubEventServiceImpl service;
    private HubEventHandler mockHandler;

    @BeforeEach
    void setUp() {
        mockHandler = mock(HubEventHandler.class);
        doReturn(DeviceAddedEventAvro.class).when(mockHandler).getPayloadType();
        service = new HubEventServiceImpl(Set.of(mockHandler));
    }

    @Test
    void testProcessCallsHandlerForSpecificPayload() {
        DeviceAddedEventAvro payload = DeviceAddedEventAvro.newBuilder()
                .setId(SENSOR_ID)
                .setType(DeviceTypeAvro.MOTION_SENSOR)
                .build();
        HubEventAvro event = HubEventAvro.newBuilder()
                .setHubId(HUB_ID)
                .setTimestamp(Instant.now())
                .setPayload(payload).build();

        service.process(event);

        verify(mockHandler, times(1)).handle(event);
    }
}
