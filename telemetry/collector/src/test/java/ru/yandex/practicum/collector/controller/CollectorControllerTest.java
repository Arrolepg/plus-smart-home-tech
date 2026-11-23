package ru.yandex.practicum.collector.controller;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.collector.dto.hub.abstrct.HubEvent;
import ru.yandex.practicum.collector.dto.hub.event.DeviceAddedEvent;
import ru.yandex.practicum.collector.dto.hub.event.DeviceRemovedEvent;
import ru.yandex.practicum.collector.dto.hub.event.ScenarioAddedEvent;
import ru.yandex.practicum.collector.dto.hub.type.DeviceType;
import ru.yandex.practicum.collector.dto.hub.type.HubEventType;
import ru.yandex.practicum.collector.dto.sensor.abstrct.SensorEvent;
import ru.yandex.practicum.collector.dto.sensor.event.ClimateSensorEvent;
import ru.yandex.practicum.collector.dto.sensor.event.LightSensorEvent;
import ru.yandex.practicum.collector.dto.sensor.event.MotionSensorEvent;
import ru.yandex.practicum.collector.dto.sensor.event.SwitchSensorEvent;
import ru.yandex.practicum.collector.service.CollectorService;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CollectorController.class)
public class CollectorControllerTest {
    private static final String API_PREFIX = "/events";
    private static final String HUB_ID = "hub-1";
    private static final String DEVICE_ID = "device-1";
    private static final String SCENARIO_NAME = "Автосвет";
    private static final String TIMESTAMP = "2026-11-22T10:00:00.000Z";

    private static final String DEVICE_ADDED_JSON = """
             {"hubId":"hub-1","id":"device-1","deviceType":"MOTION_SENSOR","type":"DEVICE_ADDED",
              "timestamp":"2026-11-22T10:00:00.000Z"}
             """;
    private static final String DEVICE_REMOVED_JSON = """
             {"hubId":"hub-1","id":"device-1","type":"DEVICE_REMOVED"}
             """;
    private static final String SCENARIO_ADDED_JSON = """
             {"hubId":"hub-1","name":"Автосвет","type":"SCENARIO_ADDED",
              "conditions":[{"sensorId":"device-1","type":"MOTION","operation":"EQUALS","value":1}],
              "actions":[{"sensorId":"device-2","type":"ACTIVATE","value":null}]}
             """;
    private static final String CLIMATE_SENSOR_JSON = """
             {"hubId":"hub-1","id":"sensor-1","type":"CLIMATE_SENSOR_EVENT",
              "temperatureC":3,"humidity":51,"co2Level":1573}
             """;
    private static final String LIGHT_SENSOR_JSON = """
             {"hubId":"hub-1","id":"sensor-1","type":"LIGHT_SENSOR_EVENT",
              "linkQuality":8,"luminosity":375}
             """;
    private static final String MOTION_SENSOR_JSON = """
             {"hubId":"hub-1","id":"sensor-1","type":"MOTION_SENSOR_EVENT",
              "linkQuality":96,"motion":true,"voltage":88}
             """;
    private static final String SWITCH_SENSOR_JSON = """
             {"hubId":"hub-1","id":"sensor-1","type":"SWITCH_SENSOR_EVENT","state":true}
             """;

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CollectorService collectorService;

    @Test
    void testCollectHubWithDeviceAdded() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DEVICE_ADDED_JSON))
                .andExpectAll(status().isOk());

        HubEvent event = captureHubEvent();
        assertAll(
                () -> assertThat(event).isInstanceOf(DeviceAddedEvent.class),
                () -> assertThat(event.getType()).isEqualTo(HubEventType.DEVICE_ADDED),
                () -> assertThat(event.getHubId()).isEqualTo(HUB_ID),
                () -> assertThat(event.getTimestamp()).isEqualTo(Instant.parse(TIMESTAMP)),
                () -> assertThat(((DeviceAddedEvent) event).getId()).isEqualTo(DEVICE_ID),
                () -> assertThat(((DeviceAddedEvent) event).getDeviceType())
                        .isEqualTo(DeviceType.MOTION_SENSOR)
        );
        verifyNoMoreInteractions(collectorService);
    }

    @Test
    void testCollectHubWithDeviceRemoved() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DEVICE_REMOVED_JSON))
                .andExpectAll(status().isOk());

        HubEvent event = captureHubEvent();
        assertAll(
                () -> assertThat(event).isInstanceOf(DeviceRemovedEvent.class),
                () -> assertThat(event.getType()).isEqualTo(HubEventType.DEVICE_REMOVED),
                () -> assertThat(((DeviceRemovedEvent) event).getId()).isEqualTo(DEVICE_ID)
        );
    }

    @Test
    void testCollectHubWithScenarioAdded() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SCENARIO_ADDED_JSON))
                .andExpectAll(status().isOk());

        ScenarioAddedEvent event = (ScenarioAddedEvent) captureHubEvent();
        assertAll(
                () -> assertThat(event.getName()).isEqualTo(SCENARIO_NAME),
                () -> assertThat(event.getConditions()).hasSize(1),
                () -> assertThat(event.getActions()).hasSize(1)
        );
    }

    @Test
    void testCollectHubWithDefaultTimestamp() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DEVICE_REMOVED_JSON))
                .andExpectAll(status().isOk());

        assertThat(captureHubEvent().getTimestamp()).isNotNull();
    }

    @Test
    void testCollectHubWithExplicitNullTimestamp() throws Exception {
        String body = """
                {"hubId":"hub-1","id":"device-1","deviceType":"MOTION_SENSOR",
                 "type":"DEVICE_ADDED","timestamp":null}
                """;

        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpectAll(status().isOk());

        assertThat(captureHubEvent().getTimestamp()).isNull();
    }

    @Test
    void testCollectHubWithEmptyHubId() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"","id":"device-1","deviceType":"MOTION_SENSOR","type":"DEVICE_ADDED"}
                                """))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(collectorService);
    }

    @Test
    void testCollectHubWithoutHubId() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id":"device-1","deviceType":"MOTION_SENSOR","type":"DEVICE_ADDED"}
                                """))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(collectorService);
    }

    @Test
    void testCollectHubWithEmptyDeviceId() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","id":"","deviceType":"MOTION_SENSOR","type":"DEVICE_ADDED"}
                                """))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(collectorService);
    }

    @Test
    void testCollectHubWithoutDeviceType() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","id":"device-1","type":"DEVICE_ADDED"}
                                """))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(collectorService);
    }

    @Test
    void testCollectHubWithShortScenarioName() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","name":"ab","type":"SCENARIO_ADDED",
                                 "conditions":[{"sensorId":"device-1",
                                                "type":"MOTION",
                                                "operation":"EQUALS",
                                                "value":"1"}],
                                 "actions":[{"sensorId":"device-2",
                                             "type":"ACTIVATE",
                                             "value":"1"}]
                                }
                                """))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(collectorService);
    }

    @Test
    void testCollectHubWithEmptyConditions() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","name":"Автосвет","type":"SCENARIO_ADDED",
                                 "conditions":[],
                                 "actions":[{"sensorId":"device-2",
                                             "type":"ACTIVATE",
                                             "value":"1"}]
                                }
                                """))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(collectorService);
    }

    @Test
    void testCollectHubWithEmptyActions() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","name":"Автосвет","type":"SCENARIO_ADDED",
                                 "conditions":[{"sensorId":"device-1",
                                                "type":"MOTION",
                                                "operation":"EQUALS",
                                                "value":"1"}],
                                 "actions":[]
                                }
                                """))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(collectorService);
    }

    @Test
    void testCollectHubWithValidationConditionsType() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","name":"Автосвет","type":"SCENARIO_ADDED",
                                 "conditions":[{"sensorId":"device-1",
                                                "operation":"EQUALS",
                                                "value":"1"}],
                                 "actions":[{"sensorId":"device-2",
                                             "type":"ACTIVATE",
                                             "value":"1"}]
                                }
                                """))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(collectorService);
    }

    @Test
    void testCollectHubWithValidationConditionsOperation() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","name":"Автосвет","type":"SCENARIO_ADDED",
                                 "conditions":[{"sensorId":"device-1",
                                                "type":"MOTION",
                                                "value":"1"}],
                                 "actions":[{"sensorId":"device-2",
                                             "type":"ACTIVATE",
                                             "value":"1"}]
                                }
                                """))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(collectorService);
    }

    @Test
    void testCollectHubWithNullConditionValue() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","name":"Автосвет","type":"SCENARIO_ADDED",
                                 "conditions":[{"sensorId":"device-1",
                                                "type":"MOTION",
                                                "operation":"EQUALS"}],
                                 "actions":[{"sensorId":"device-2",
                                             "type":"ACTIVATE",
                                             "value":"1"}]
                                }
                                """))
                .andExpectAll(status().isOk());

        ScenarioAddedEvent event = (ScenarioAddedEvent) captureHubEvent();
        assertAll(
                () -> assertThat(event.getName()).isEqualTo(SCENARIO_NAME),
                () -> assertNull(event.getConditions().getFirst().getValue())
        );
    }

    @Test
    void testCollectHubWithValidationActionsType() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","name":"Автосвет","type":"SCENARIO_ADDED",
                                 "conditions":[{"sensorId":"device-1",
                                                "type":"MOTION",
                                                "operation":"EQUALS",
                                                "value":"1"}],
                                 "actions":[{"sensorId":"device-2",
                                             "value":"1"}]
                                }
                                """))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(collectorService);
    }

    @Test
    void testCollectHubWithValidationActionsSensorId() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","name":"Автосвет","type":"SCENARIO_ADDED",
                                 "conditions":[{"sensorId":"device-1",
                                                "type":"MOTION",
                                                "operation":"EQUALS",
                                                "value":"1"}],
                                 "actions":[{"type":"ACTIVATE",
                                             "value":"1"}]
                                }
                                """))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(collectorService);
    }

    @Test
    void testCollectHubWithNullValueAction() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","name":"Автосвет","type":"SCENARIO_ADDED",
                                 "conditions":[{"sensorId":"device-1",
                                                "type":"MOTION",
                                                "operation":"EQUALS",
                                                "value":"1"}],
                                 "actions":[{"sensorId":"device-2",
                                             "type":"ACTIVATE"}]
                                }
                                """))
                .andExpectAll(status().isOk());

        ScenarioAddedEvent event = (ScenarioAddedEvent) captureHubEvent();
        assertAll(
                () -> assertThat(event.getName()).isEqualTo(SCENARIO_NAME),
                () -> assertNull(event.getActions().getFirst().getValue())
        );
    }

    @Test
    void testCollectHubWithoutType() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","id":"device-1","deviceType":"MOTION_SENSOR"}
                                """))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(collectorService);
    }

    @Test
    void testCollectHubWithUnknownType() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/hubs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","type":"UNKNOWN_EVENT"}
                                """))
                .andExpectAll(status().is4xxClientError());

        verifyNoInteractions(collectorService);
    }

    @Test
    void testCollectSensorWithClimateSensor() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/sensors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CLIMATE_SENSOR_JSON))
                .andExpectAll(status().isOk());

        SensorEvent event = captureSensorEvent();
        assertAll(
                () -> assertThat(event).isInstanceOf(ClimateSensorEvent.class),
                () -> assertThat(event.getHubId()).isEqualTo(HUB_ID)
        );
        verifyNoMoreInteractions(collectorService);
    }

    @Test
    void testCollectSensorWithLightSensor() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/sensors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(LIGHT_SENSOR_JSON))
                .andExpectAll(status().isOk());

        assertThat(captureSensorEvent()).isInstanceOf(LightSensorEvent.class);
    }

    @Test
    void testCollectSensorWithMotionSensor() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/sensors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(MOTION_SENSOR_JSON))
                .andExpectAll(status().isOk());

        assertThat(captureSensorEvent()).isInstanceOf(MotionSensorEvent.class);
    }

    @Test
    void testCollectSensorWithSwitchSensor() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/sensors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SWITCH_SENSOR_JSON))
                .andExpectAll(status().isOk());

        assertThat(captureSensorEvent()).isInstanceOf(SwitchSensorEvent.class);
    }

    @Test
    void testCollectSensorWithEmptyId() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/sensors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","id":"","type":"SWITCH_SENSOR_EVENT","state":true}
                                """))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(collectorService);
    }

    @Test
    void testCollectSensorWithoutType() throws Exception {
        mockMvc.perform(post(API_PREFIX + "/sensors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hubId":"hub-1","id":"sensor-1","state":true}
                                """))
                .andExpectAll(status().isBadRequest());

        verifyNoInteractions(collectorService);
    }

    private HubEvent captureHubEvent() {
        ArgumentCaptor<HubEvent> captor = ArgumentCaptor.forClass(HubEvent.class);
        verify(collectorService).collectHubEvent(captor.capture());
        verify(collectorService, never()).collectSensorEvent(any());
        return captor.getValue();
    }

    private SensorEvent captureSensorEvent() {
        ArgumentCaptor<SensorEvent> captor = ArgumentCaptor.forClass(SensorEvent.class);
        verify(collectorService).collectSensorEvent(captor.capture());
        verify(collectorService, never()).collectHubEvent(any());
        return captor.getValue();
    }
}