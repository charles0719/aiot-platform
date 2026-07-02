package com.raven.aiot.infrastructure.device;

import com.raven.aiot.domain.device.Device;

import java.util.Optional;

public interface DeviceRegistry {

    Optional<Device> findByDeviceId(String deviceId);
}
