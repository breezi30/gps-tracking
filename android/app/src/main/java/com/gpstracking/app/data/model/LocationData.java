package com.gpstracking.app.data.model;

import java.util.Date;

/**
 * 位置数据模型
 */
public class LocationData {
    private String deviceId;
    private double latitude;
    private double longitude;
    private long timestamp;
    private float accuracy;
    private float speed;
    private double altitude;
    private Date createdAt;
    
    public LocationData() {
    }
    
    public LocationData(String deviceId, double latitude, double longitude, long timestamp, float accuracy, float speed, double altitude) {
        this.deviceId = deviceId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.timestamp = timestamp;
        this.accuracy = accuracy;
        this.speed = speed;
        this.altitude = altitude;
        this.createdAt = new Date();
    }
    
    public String getDeviceId() {
        return deviceId;
    }
    
    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }
    
    public double getLatitude() {
        return latitude;
    }
    
    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }
    
    public double getLongitude() {
        return longitude;
    }
    
    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }
    
    public long getTimestamp() {
        return timestamp;
    }
    
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
    
    public float getAccuracy() {
        return accuracy;
    }
    
    public void setAccuracy(float accuracy) {
        this.accuracy = accuracy;
    }
    
    public float getSpeed() {
        return speed;
    }
    
    public void setSpeed(float speed) {
        this.speed = speed;
    }
    
    public double getAltitude() {
        return altitude;
    }
    
    public void setAltitude(double altitude) {
        this.altitude = altitude;
    }
    
    public Date getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }
    
    @Override
    public String toString() {
        return "LocationData{" +
                "\n  deviceId='" + deviceId + '\'' +
                ",\n  latitude=" + latitude +
                ",\n  longitude=" + longitude +
                ",\n  timestamp=" + timestamp +
                ",\n  accuracy=" + accuracy +
                ",\n  speed=" + speed +
                ",\n  altitude=" + altitude +
                "\n}";
    }
}
