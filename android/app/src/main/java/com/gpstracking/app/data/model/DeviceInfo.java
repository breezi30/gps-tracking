package com.gpstracking.app.data.model;

import java.util.Date;

/**
 * 设备信息模型
 */
public class DeviceInfo {
    private String deviceId;
    private String deviceName;
    private String status;
    private Date lastSeen;
    private Date createdAt;
    private Date updatedAt;
    
    public DeviceInfo() {
    }
    
    public DeviceInfo(String deviceId, String deviceName, String status) {
        this.deviceId = deviceId;
        this.deviceName = deviceName;
        this.status = status;
        this.lastSeen = new Date();
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }
    
    public String getDeviceId() {
        return deviceId;
    }
    
    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }
    
    public String getDeviceName() {
        return deviceName;
    }
    
    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }
    
    public String getStatus() {
        return status;
    }
    
    public void setStatus(String status) {
        this.status = status;
    }
    
    public Date getLastSeen() {
        return lastSeen;
    }
    
    public void setLastSeen(Date lastSeen) {
        this.lastSeen = lastSeen;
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
                "\n  deviceId='" + deviceId + '\'' +
                ",\n  deviceName='" + deviceName + '\'' +
                ",\n  status='" + status + '\'' +
                ",\n  lastSeen=" + lastSeen +
                "\n}";
    }
}
