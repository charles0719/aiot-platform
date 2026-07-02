package com.raven.aiot.domain.device;

import java.util.Map;

public record Device(
        String deviceId,
        String productKey,
        String tenantId,
        String siteId,
        DeviceType deviceType,
        DeviceStatus status,
        Map<String, String> tags
) {
}
