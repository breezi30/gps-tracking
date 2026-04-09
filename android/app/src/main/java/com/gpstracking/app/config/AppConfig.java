package com.gpstracking.app.config;

/**
 * 应用配置
 */
public class AppConfig {
    // 服务器配置
    public static final String DEFAULT_SERVER_URL = "http://144.202.124.80:3000";
    
    // 位置采集配置
    public static final long DEFAULT_LOCATION_INTERVAL = 60 * 1000; // 默认60秒
    public static final float DEFAULT_LOCATION_DISTANCE = 10f; // 默认10米
    
    // 上传配置
    public static final int BATCH_UPLOAD_SIZE = 10;
    public static final int MAX_QUEUE_SIZE = 100;
    public static final int RETRY_COUNT = 3;
    public static final long RETRY_DELAY = 5000;
    
    // 加密配置
    public static final String ENCRYPTION_KEY = "GPS1234567890ABC";
    
    // 网络配置
    public static final int CONNECTION_TIMEOUT = 30000; // 30秒
    public static final int READ_TIMEOUT = 30000; // 30秒
    public static final int WRITE_TIMEOUT = 30000; // 30秒
    
    // 电池优化配置
    public static final int LOW_BATTERY_THRESHOLD = 20; // 20%
    
    // 位置更新策略
    public static final float MIN_LOCATION_CHANGE = 5f; // 最小位置变化（米）
    public static final float NORMAL_UPDATE_INTERVAL = 3f; // 正常情况下每3米上报一次
    public static final float LARGE_UPDATE_INTERVAL = 10f; // 大距离移动时每10米上报一次
    public static final float LARGE_DISTANCE_THRESHOLD = 15f; // 大距离移动阈值（米）
    
    // 高速阈值
    public static final float HIGH_SPEED_THRESHOLD = 10.0f; // 10米/秒
    
    // 时间配置
    public static final long MIN_INTERVAL = 30 * 1000; // 最小30秒
    public static final long MAX_INTERVAL = 15 * 60 * 1000; // 最大15分钟
}
