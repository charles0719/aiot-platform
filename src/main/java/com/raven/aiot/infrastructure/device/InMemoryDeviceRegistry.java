package com.raven.aiot.infrastructure.device;

import com.raven.aiot.domain.device.Device;
import com.raven.aiot.domain.device.DeviceStatus;
import com.raven.aiot.domain.device.DeviceType;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

@Component
public class InMemoryDeviceRegistry implements DeviceRegistry {

    private final Map<String, Device> devices = Map.of(
            "sensor-1001", new Device(
                    "sensor-1001",
                    "env-sensor-v1",
                    "tenant-a",
                    "factory-shanghai",
                    DeviceType.SENSOR,
                    DeviceStatus.ONLINE,
                    Map.of("floor", "3", "zone", "A")
            ),
            "meter-2001", new Device(
                    "meter-2001",
                    "power-meter-v2",
                    "tenant-a",
                    "factory-shanghai",
                    DeviceType.METER,
                    DeviceStatus.ONLINE,
                    Map.of("line", "west", "workshop", "assembly")
            )
    );

    @Override
    public Optional<Device> findByDeviceId(String deviceId) {
        return Optional.ofNullable(devices.get(deviceId));
    }
}
