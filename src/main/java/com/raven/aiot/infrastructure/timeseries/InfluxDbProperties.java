package com.raven.aiot.infrastructure.timeseries;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aiot.timeseries.influxdb")
public class InfluxDbProperties {

    private String url = "http://127.0.0.1:8086";
    private String token = "demo-token-123456";
    private String org = "raven-org";
    private String bucket = "device-metrics";

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getOrg() {
        return org;
    }

    public void setOrg(String org) {
        this.org = org;
    }

    public String getBucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }
}
