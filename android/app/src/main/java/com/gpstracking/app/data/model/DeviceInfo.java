package com.gpstracking.app.data.model;

import java.util.Date;

/**
 * 设备信息模型
 */
public class DeviceInfo {
    private String deviceId;
    private String name;
    private String lastLocationId;
    private Date lastOnline;
    private String status;
    private Date createdAt;
    private Date updatedAt;

    public DeviceInfo() {
    }

    public DeviceInfo(String deviceId) {
        this.deviceId = deviceId;
        this.name = "Device " + deviceId;
        this.lastOnline = new Date();
        this.status = "offline";
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    public DeviceInfo(String deviceId, String name) {
        this.deviceId = deviceId;
        this.name = name;
        this.lastOnline = new Date();
        this.status = "offline";
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLastLocationId() {
        return lastLocationId;
    }

    public void setLastLocationId(String lastLocationId) {
        this.lastLocationId = lastLocationId;
    }

    public Date getLastOnline() {
        return lastOnline;
    }

    public void setLastOnline(Date lastOnline) {
        this.lastOnline = lastOnline;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        return "DeviceInfo{" +
                "deviceId='" + deviceId + '\'' +
                ", name='" + name + '\'' +
                ", status='" + status + '\'' +
                ", lastOnline=" + lastOnline +
                '}';
    }
}