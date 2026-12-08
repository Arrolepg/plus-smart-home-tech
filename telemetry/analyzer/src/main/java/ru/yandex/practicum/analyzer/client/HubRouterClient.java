package ru.yandex.practicum.analyzer.client;

import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.grpc.telemetry.event.DeviceActionRequest;
import ru.yandex.practicum.grpc.telemetry.hubrouter.HubRouterControllerGrpc;

@Slf4j
@Service
public class HubRouterClient {
    private final HubRouterControllerGrpc.HubRouterControllerBlockingStub stub;

    public HubRouterClient(@GrpcClient("hub-router") HubRouterControllerGrpc.HubRouterControllerBlockingStub stub) {
        this.stub = stub;
    }

    public void sendDeviceAction(DeviceActionRequest deviceActionRequest) {
        log.info("Sending device action request for hub with id = {}", deviceActionRequest.getHubId());

        try {
            stub.handleDeviceAction(deviceActionRequest);

            log.info("Successfully send device action for sensor with id = {}",
                    deviceActionRequest.getAction().getSensorId());
        } catch (Exception e) {
            log.error("Failed to send device action", e);
        }
    }
}
