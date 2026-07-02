package com.raven.aiot.infrastructure.timeseries;

import com.influxdb.client.InfluxDBClient;
import com.influxdb.client.InfluxDBClientFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(InfluxDbProperties.class)
@ConditionalOnProperty(prefix = "aiot.timeseries", name = "backend", havingValue = "influxdb")
public class InfluxDbConfiguration {

    @Bean
    public InfluxDBClient influxDBClient(InfluxDbProperties properties) {
        requireText(properties.getUrl(), "aiot.timeseries.influxdb.url");
        requireText(properties.getToken(), "aiot.timeseries.influxdb.token");
        requireText(properties.getOrg(), "aiot.timeseries.influxdb.org");
        requireText(properties.getBucket(), "aiot.timeseries.influxdb.bucket");

        return InfluxDBClientFactory.create(
                properties.getUrl(),
                properties.getToken().toCharArray(),
                properties.getOrg(),
                properties.getBucket()
        );
    }

    private void requireText(String value, String propertyName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Missing required property: " + propertyName);
        }
    }
}
