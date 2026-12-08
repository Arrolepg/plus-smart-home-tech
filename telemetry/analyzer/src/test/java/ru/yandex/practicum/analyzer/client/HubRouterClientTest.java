package ru.yandex.practicum.analyzer.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.grpc.telemetry.event.ActionTypeProto;
import ru.yandex.practicum.grpc.telemetry.event.DeviceActionProto;
import ru.yandex.practicum.grpc.telemetry.event.DeviceActionRequest;
import ru.yandex.practicum.grpc.telemetry.hubrouter.HubRouterControllerGrpc;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class HubRouterClientTest {
    private static final String HUB_ID = "hub-1";
    private static final String SENSOR_ID = "sensor-1";

    @Mock
    private HubRouterControllerGrpc.HubRouterControllerBlockingStub stub;

    private HubRouterClient client;

    @BeforeEach
    void setUp() {
        client = new HubRouterClient(stub);
    }

    @Test
    void testSendDeviceActionSuccess() {
        DeviceActionRequest request = createRequest();
        client.sendDeviceAction(request);
        verify(stub, times(1)).handleDeviceAction(request);
    }

    @Test
    void testSendDeviceActionSwallowsException() {
        DeviceActionRequest request = createRequest();
        doThrow(new RuntimeException("gRPC error"))
                .when(stub).handleDeviceAction(any(DeviceActionRequest.class));

        assertThatCode(() -> client.sendDeviceAction(request)).doesNotThrowAnyException();
        verify(stub, times(1)).handleDeviceAction(request);
    }

    private DeviceActionRequest createRequest() {
        return DeviceActionRequest.newBuilder()
                .setHubId(HUB_ID)
                .setScenarioName("test")
                .setAction(DeviceActionProto.newBuilder()
                        .setSensorId(SENSOR_ID)
                        .setActionType(ActionTypeProto.ACTIVATE)
                        .build())
                .build();
    }
}
