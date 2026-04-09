package com.gpstracking.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.gson.Gson;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class LocationService extends Service implements LocationListener {

    public static final String ACTION_START = "ACTION_START";
    public static final String ACTION_STOP = "ACTION_STOP";
    private static final String CHANNEL_ID = "location_service_channel";
    private static final int NOTIFICATION_ID = 1;
    
    // 配置参数
    private long LOCATION_INTERVAL = 60 * 1000; // 默认60秒
    private static final float LOCATION_DISTANCE = 10f; // 10米
    private static final float MIN_LOCATION_CHANGE = 5f; // 最小位置变化（米）- 从10米改为5米
    private static final float NORMAL_UPDATE_INTERVAL = 3f; // 正常情况下每3米上报一次 - 从5米改为3米
    private static final float LARGE_UPDATE_INTERVAL = 10f; // 大距离移动时每10米上报一次 - 从20米改为10米
    private static final float LARGE_DISTANCE_THRESHOLD = 15f; // 大距离移动阈值（米）- 从20米改为15米
    
    // 动态调整参数
    private static final long MIN_INTERVAL = 30 * 1000; // 最小30秒
    private static final long MAX_INTERVAL = 15 * 60 * 1000; // 最大15分钟
    private static final float HIGH_SPEED_THRESHOLD = 10.0f; // 高速阈值（米/秒）
    private static final int LOW_BATTERY_THRESHOLD = 20; // 低电量阈值（%）
    
    private FusedLocationProviderClient fusedLocationClient;
    private LocationRequest locationRequest;
    private LocationCallback locationCallback;
    private LocationManager locationManager;
    private String deviceId;
    private OkHttpClient httpClient;
    private Gson gson;
    private Handler uploadHandler;
    private Runnable uploadRunnable;
    private Location lastLocation;
    private long lastUploadTime;
    private SharedPreferences sharedPreferences;
    private List<Map<String, Object>> locationQueue = new ArrayList<>();
    private static final int BATCH_UPLOAD_SIZE = 2; // 批量上传数量
    private static final int MAX_QUEUE_SIZE = 100; // 最大队列大小
    private static final int[] BATCH_SIZES = {2, 5, 10}; // 根据网络类型的批大小
    private int uploadSuccessCount = 0;
    private int uploadAttemptCount = 0;
    private Location lastReportedLocation = null; // 上次上报的位置
    private float currentUpdateInterval = NORMAL_UPDATE_INTERVAL; // 当前更新间隔
    
    private final IBinder binder = new LocalBinder();

    public class LocalBinder extends Binder {
        LocationService getService() {
            return LocationService.this;
        }
    }
    
    /**
     * 更新设备ID，使新的设备ID立即生效
     * @param newDeviceId 新的设备ID
     */
    public void updateDeviceId(String newDeviceId) {
        this.deviceId = newDeviceId;
        Log.d("LocationService", "设备ID已更新: " + newDeviceId);
    }
    
    /**
     * 更新上传频率，使新的上传频率立即生效
     * @param minutes 上传频率（分钟）
     */
    public void updateUploadInterval(int minutes) {
        long newInterval = minutes * 60 * 1000;
        if (newInterval != LOCATION_INTERVAL) {
            LOCATION_INTERVAL = newInterval;
            Log.d("LocationService", "上传频率已更新: " + minutes + "分钟");
            
            // 如果服务正在运行，重新设置位置请求
            if (locationRequest != null) {
                locationRequest.setInterval(LOCATION_INTERVAL);
                locationRequest.setFastestInterval(LOCATION_INTERVAL / 2);
                
                // 重新注册位置更新
                stopLocationUpdates();
                try {
                    fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
                } catch (SecurityException e) {
                    Log.e("LocationService", "位置权限被拒绝", e);
                }
            }
            
            // 重新设置上传任务
            if (uploadHandler != null && uploadRunnable != null) {
                uploadHandler.removeCallbacks(uploadRunnable);
                uploadHandler.postDelayed(uploadRunnable, LOCATION_INTERVAL);
            }
        }
    }
    
    /**
     * 立即上传设备ID和GPS数据
     * 简化版：直接获取最新位置并上传一条数据
     */
    public void uploadNow() {
        Log.d("LocationService", "========================================");
        Log.d("LocationService", "【uploadNow】收到立即上传请求");
        Log.d("LocationService", "当前设备ID: " + deviceId);
        
        // 检查网络状态
        boolean networkAvailable = isNetworkAvailable();
        if (!networkAvailable) {
            Log.e("LocationService", "✗ 网络不可用，无法上传");
            return;
        }
        
        // 尝试获取最新位置
        try {
            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                if (location != null) {
                    Log.d("LocationService", "✓ 成功获取位置: " + location.getLatitude() + ", " + location.getLongitude());
                    
                    // 立即上传单条数据
                    uploadSingleLocation(location);
                } else {
                    Log.e("LocationService", "✗ 无法获取位置");
                }
            }).addOnFailureListener(e -> {
                Log.e("LocationService", "✗ 获取位置失败: " + e.getMessage());
            });
        } catch (SecurityException e) {
            Log.e("LocationService", "✗ 位置权限被拒绝", e);
        }
        
        Log.d("LocationService", "========================================");
    }
    
    /**
     * 上传单条位置数据
     */
    private void uploadSingleLocation(Location location) {
        Log.d("LocationService", "【uploadSingleLocation】开始上传单条位置数据");
        
        // 创建位置数据
        Map<String, Object> locationData = new HashMap<>();
        locationData.put("deviceId", deviceId);
        locationData.put("latitude", location.getLatitude());
        locationData.put("longitude", location.getLongitude());
        locationData.put("timestamp", System.currentTimeMillis());
        locationData.put("accuracy", location.getAccuracy());
        locationData.put("speed", location.getSpeed());
        locationData.put("altitude", location.getAltitude());
        
        // 转换为JSON
        String json = gson.toJson(locationData);
        Log.d("LocationService", "请求数据: " + json);
        
        // 创建HTTP请求
        RequestBody body = RequestBody.create(json, MediaType.parse("application/json; charset=utf-8"));
        Request request = new Request.Builder()
                .url(getServerBaseUrl() + "/api/locations/upload")
                .post(body)
                .build();
        
        // 发送请求
        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    String responseBody = response.body().string();
                    Log.d("LocationService", "✓ 上传成功: " + responseBody);
                } else {
                    Log.e("LocationService", "✗ 上传失败: HTTP " + response.code());
                }
            }
            
            @Override
            public void onFailure(Call call, IOException e) {
                Log.e("LocationService", "✗ 上传失败: " + e.getMessage());
            }
        });
    }

    @Override
    public void onCreate() {
        super.onCreate();
        sharedPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE);
        
        // 加载上传频率设置
        int defaultInterval = 5; // 默认5分钟
        int intervalMinutes = sharedPreferences.getInt("uploadInterval", defaultInterval);
        LOCATION_INTERVAL = intervalMinutes * 60 * 1000;
        
        // 加载设备ID
        deviceId = sharedPreferences.getString("deviceId", null);
        if (deviceId == null) {
            deviceId = UUID.randomUUID().toString();
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putString("deviceId", deviceId);
            editor.apply();
        }
        
        httpClient = new OkHttpClient.Builder()
                .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)  // 减少连接超时
                .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)     // 减少读取超时
                .writeTimeout(15, java.util.concurrent.TimeUnit.SECONDS)    // 减少写入超时
                .connectionPool(new okhttp3.ConnectionPool(5, 10000, java.util.concurrent.TimeUnit.MILLISECONDS)) // 连接池配置
                .retryOnConnectionFailure(true) // 自动重试连接失败
                .build();
        gson = new Gson();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        createNotificationChannel();
        
        // 初始化上传处理器
        uploadHandler = new Handler(Looper.getMainLooper());
        uploadRunnable = new Runnable() {
            @Override
            public void run() {
                if (lastLocation != null) {
                    uploadLocation(lastLocation);
                }
                uploadHandler.postDelayed(this, LOCATION_INTERVAL);
            }
        };
        
        // 检查是否需要自动启动服务
        boolean shouldStart = sharedPreferences.getBoolean("serviceRunning", false);
        if (shouldStart) {
            Log.d("LocationService", "服务重启，自动恢复位置追踪");
            startLocationUpdates();
            startUploading();
            startForeground(NOTIFICATION_ID, createNotification());
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d("LocationService", "服务启动，action: " + (intent != null ? intent.getAction() : "null"));
        if (intent != null) {
            String action = intent.getAction();
            if (ACTION_START.equals(action)) {
                Log.d("LocationService", "开始位置更新");
                startLocationUpdates();
                Log.d("LocationService", "开始上传");
                startUploading();
                Log.d("LocationService", "启动前台服务");
                startForeground(NOTIFICATION_ID, createNotification());
                
                // 保存服务运行状态
                SharedPreferences.Editor editor = sharedPreferences.edit();
                editor.putBoolean("serviceRunning", true);
                editor.apply();
                
                Log.d("LocationService", "服务启动完成");
            } else if (ACTION_STOP.equals(action)) {
                Log.d("LocationService", "停止位置更新");
                stopLocationUpdates();
                Log.d("LocationService", "停止上传");
                stopUploading();
                Log.d("LocationService", "停止前台服务");
                stopForeground(true);
                
                // 清除服务运行状态
                SharedPreferences.Editor editor = sharedPreferences.edit();
                editor.putBoolean("serviceRunning", false);
                editor.apply();
                
                Log.d("LocationService", "停止服务");
                stopSelf();
            }
        }
        return START_STICKY;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "位置追踪服务",
                    NotificationManager.IMPORTANCE_LOW
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private Notification createNotification() {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_compass)
                .setContentTitle("GPS定位服务")
                .setContentText("正在后台运行...")
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setOngoing(true);
        return builder.build();
    }

    private void startLocationUpdates() {
        Log.d("LocationService", "开始启动位置更新");
        updateLocationInterval(null); // 初始设置
        
        Log.d("LocationService", "创建位置请求，间隔: " + (LOCATION_INTERVAL / 1000) + "秒");
        locationRequest = LocationRequest.create()
                .setInterval(LOCATION_INTERVAL)
                .setFastestInterval(LOCATION_INTERVAL / 2)
                .setPriority(LocationRequest.PRIORITY_BALANCED_POWER_ACCURACY)
                .setSmallestDisplacement(LOCATION_DISTANCE);

        Log.d("LocationService", "创建位置回调");
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                Log.d("LocationService", "收到位置结果: " + (locationResult != null ? locationResult.getLocations().size() : 0) + "个位置");
                if (locationResult != null) {
                    for (Location location : locationResult.getLocations()) {
                        Log.d("LocationService", "处理新位置: " + location.getLatitude() + ", " + location.getLongitude());
                        handleNewLocation(location);
                        updateLocationInterval(location); // 根据位置更新频率
                    }
                }
            }
        };

        try {
            Log.d("LocationService", "请求位置更新");
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
            Log.d("LocationService", "位置更新请求成功");
        } catch (SecurityException e) {
            Log.e("LocationService", "位置权限被拒绝", e);
        }
    }
    
    private void updateLocationInterval(Location location) {
        int batteryLevel = getBatteryLevel();
        float speed = location != null ? location.getSpeed() : 0.0f;
        
        long newInterval = LOCATION_INTERVAL;
        
        // 根据速度调整
        if (speed > HIGH_SPEED_THRESHOLD) {
            // 高速移动时，增加更新频率
            newInterval = MIN_INTERVAL;
        } else if (speed == 0.0f) {
            // 静止时，保持一定的更新频率，最多3分钟
            newInterval = Math.min(MAX_INTERVAL, 3 * 60 * 1000);
        }
        
        // 根据电池电量调整
        if (batteryLevel < LOW_BATTERY_THRESHOLD) {
            // 低电量时，减少更新频率，但不超过5分钟
            newInterval = Math.min(Math.max(newInterval, MAX_INTERVAL / 2), 5 * 60 * 1000);
        }
        
        // 应用新的间隔
        if (newInterval != LOCATION_INTERVAL) {
            LOCATION_INTERVAL = newInterval;
            Log.d("LocationService", "更新位置间隔: " + (LOCATION_INTERVAL / 1000) + "秒, 电池电量: " + batteryLevel + "%, 速度: " + speed + "m/s");
            
            // 重新设置位置请求
            if (locationRequest != null) {
                locationRequest.setInterval(LOCATION_INTERVAL);
                locationRequest.setFastestInterval(LOCATION_INTERVAL / 2);
                
                // 重新注册位置更新
                stopLocationUpdates();
                try {
                    fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
                } catch (SecurityException e) {
                    Log.e("LocationService", "位置权限被拒绝", e);
                }
            }
        }
    }
    
    private int getBatteryLevel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
            android.content.IntentFilter intentFilter = new android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED);
            android.content.Intent batteryStatus = getApplicationContext().registerReceiver(null, intentFilter);
            if (batteryStatus != null) {
                int level = batteryStatus.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1);
                int scale = batteryStatus.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1);
                if (level != -1 && scale != -1) {
                    return (int) ((level / (float) scale) * 100);
                }
            }
        } else {
            // 旧版本API
            android.os.BatteryManager batteryManager = (android.os.BatteryManager) getSystemService(BATTERY_SERVICE);
            if (batteryManager != null) {
                return batteryManager.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY);
            }
        }
        return 100; // 默认返回100%
    }

    private void stopLocationUpdates() {
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }

    private void startUploading() {
        uploadHandler.post(uploadRunnable);
    }

    private void stopUploading() {
        uploadHandler.removeCallbacks(uploadRunnable);
    }

    private void handleNewLocation(Location location) {
        lastLocation = location;
        Log.d("LocationService", "========================================");
        Log.d("LocationService", "获取到新位置: " + location.getLatitude() + ", " + location.getLongitude());
        Log.d("LocationService", "当前设备ID: " + deviceId);
        Log.d("LocationService", "当前队列大小: " + locationQueue.size());
        Log.d("LocationService", "服务器地址: " + getServerBaseUrl());
        
        // 检查是否需要上报
        if (shouldReportLocation(location)) {
            Log.d("LocationService", "✓ 位置变化超过阈值，准备上报");
            
            // 将位置数据添加到队列
            Map<String, Object> locationData = new HashMap<>();
            locationData.put("deviceId", deviceId);
            locationData.put("latitude", location.getLatitude());
            locationData.put("longitude", location.getLongitude());
            locationData.put("timestamp", System.currentTimeMillis());
            locationData.put("accuracy", location.getAccuracy());
            locationData.put("speed", location.getSpeed());
            locationData.put("altitude", location.getAltitude());
            
            locationQueue.add(locationData);
            Log.d("LocationService", "✓ 位置数据已添加到队列，当前队列大小: " + locationQueue.size());
            
            // 本地加密存储
            saveLocationLocally(locationData);
            
            // 更新上次上报位置
            lastReportedLocation = location;
            
            // 如果队列达到批量上传大小，立即上传
            if (locationQueue.size() >= BATCH_UPLOAD_SIZE) {
                Log.d("LocationService", "✓ 队列达到批量上传大小(" + BATCH_UPLOAD_SIZE + ")，开始上传");
                uploadBatchLocations();
            } else {
                Log.d("LocationService", "队列未达到批量上传大小(" + locationQueue.size() + "/" + BATCH_UPLOAD_SIZE + ")，等待更多数据");
            }
        } else {
            Log.d("LocationService", "✗ 位置变化小于阈值，不上报");
        }
        Log.d("LocationService", "========================================");
    }
    
    private boolean shouldReportLocation(Location location) {
        // 如果是首次位置，直接上报
        if (lastReportedLocation == null) {
            return true;
        }
        
        // 计算距离
        float distance = location.distanceTo(lastReportedLocation);
        Log.d("LocationService", "与上次上报位置的距离: " + distance + " 米");
        
        // 如果距离小于最小位置变化，不上报
        if (distance < MIN_LOCATION_CHANGE) {
            return false;
        }
        
        // 检查是否需要调整更新间隔
        if (distance > LARGE_DISTANCE_THRESHOLD) {
            Log.d("LocationService", "大距离移动，调整为每20米上报一次");
            currentUpdateInterval = LARGE_UPDATE_INTERVAL;
        } else {
            currentUpdateInterval = NORMAL_UPDATE_INTERVAL;
        }
        
        // 检查是否达到当前更新间隔
        if (distance >= currentUpdateInterval) {
            return true;
        }
        
        return false;
    }
    
    private void saveLocationLocally(Map<String, Object> locationData) {
        try {
            // 加密位置数据
            String json = gson.toJson(locationData);
            String encryptedData = encrypt(json);
            
            // 存储到SharedPreferences
            SharedPreferences.Editor editor = sharedPreferences.edit();
            String key = "location_" + System.currentTimeMillis();
            editor.putString(key, encryptedData);
            editor.apply();
            
            Log.d("LocationService", "位置数据已本地加密存储");
        } catch (Exception e) {
            Log.e("LocationService", "本地存储失败: " + e.getMessage());
        }
    }

    private void uploadLocation(Location location) {
        // 直接调用批量上传
        uploadBatchLocations();
    }
    
    private static final String ENCRYPTION_KEY = "GPS1234567890ABC";
    
    // 服务器地址配置 - 可以从设置中读取
    private String getServerBaseUrl() {
        // 优先从SharedPreferences读取，否则使用默认值
        String serverUrl = sharedPreferences.getString("serverUrl", null);
        if (serverUrl != null && !serverUrl.isEmpty()) {
            return serverUrl;
        }
        // 默认服务器地址
        return "http://144.202.124.80:3000";
    }
    
    private boolean isNetworkAvailable() {
        android.net.ConnectivityManager connectivityManager = 
                (android.net.ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        android.net.NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
        return activeNetworkInfo != null && activeNetworkInfo.isConnected();
    }
    
    private boolean isServerReachable() {
        Log.e("LocationService", "isServerReachable() 方法已被禁用，避免 NetworkOnMainThreadException");
        // 直接返回 true，让上传操作在后台线程中处理
        return true;
    }
    
    // 异步检查服务器可达性的方法（备用）
    private void checkServerReachabilityAsync(final ServerReachabilityCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String baseUrl = getServerBaseUrl();
                    Log.d("LocationService", "检查服务器可达性: " + baseUrl + "/health");
                    
                    // 使用HTTP请求检查服务器是否可达
                    Request request = new Request.Builder()
                            .url(baseUrl + "/health")
                            .get()
                            .build();
                    
                    // 使用同步请求，设置3秒超时
                    OkHttpClient pingClient = new OkHttpClient.Builder()
                            .connectTimeout(3, java.util.concurrent.TimeUnit.SECONDS)
                            .readTimeout(3, java.util.concurrent.TimeUnit.SECONDS)
                            .build();
                    
                    Response response = pingClient.newCall(request).execute();
                    boolean reachable = response.isSuccessful();
                    int responseCode = response.code();
                    response.close();
                    
                    Log.d("LocationService", "服务器可达性检查: " + reachable + ", HTTP状态码: " + responseCode);
                    if (callback != null) {
                        callback.onResult(reachable);
                    }
                } catch (java.net.UnknownHostException e) {
                    Log.e("LocationService", "服务器不可达: 无法解析主机名 - " + e.getMessage());
                    if (callback != null) {
                        callback.onResult(false);
                    }
                } catch (java.net.SocketTimeoutException e) {
                    Log.e("LocationService", "服务器不可达: 连接超时 - " + e.getMessage());
                    if (callback != null) {
                        callback.onResult(false);
                    }
                } catch (java.io.IOException e) {
                    Log.e("LocationService", "服务器不可达: IO错误 - " + e.getMessage());
                    if (callback != null) {
                        callback.onResult(false);
                    }
                } catch (Exception e) {
                    Log.e("LocationService", "服务器不可达: 未知错误 - " + e.getClass().getName() + " - " + e.getMessage());
                    if (callback != null) {
                        callback.onResult(false);
                    }
                }
            }
        }).start();
    }
    
    // 服务器可达性回调接口
    private interface ServerReachabilityCallback {
        void onResult(boolean reachable);
    }
    
    private int getNetworkType() {
        android.net.ConnectivityManager connectivityManager = 
                (android.net.ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        android.net.NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
        
        if (activeNetworkInfo == null) {
            return 0; // 无网络
        }
        
        int type = activeNetworkInfo.getType();
        if (type == android.net.ConnectivityManager.TYPE_WIFI) {
            return 2; // WiFi
        } else if (type == android.net.ConnectivityManager.TYPE_MOBILE) {
            return 1; // 移动网络
        }
        return 0; // 其他网络
    }
    
    private void uploadBatchLocations() {
        Log.d("LocationService", "========================================");
        Log.d("LocationService", "【uploadBatchLocations】尝试上传位置数据");
        Log.d("LocationService", "队列大小: " + locationQueue.size());
        Log.d("LocationService", "上次上传时间: " + lastUploadTime);
        Log.d("LocationService", "当前时间: " + System.currentTimeMillis());
        Log.d("LocationService", "服务器地址: " + getServerBaseUrl());
        
        if (locationQueue.isEmpty()) {
            Log.e("LocationService", "✗ 队列为空，跳过上传");
            return;
        }
        
        // 检查网络状态
        boolean networkAvailable = isNetworkAvailable();
        Log.d("LocationService", "网络状态: " + (networkAvailable ? "可用" : "不可用"));
        if (!networkAvailable) {
            Log.e("LocationService", "✗ 网络不可用，跳过上传");
            return;
        }
        
        // 检查服务器是否可达
        boolean serverReachable = isServerReachable();
        Log.d("LocationService", "服务器可达性: " + (serverReachable ? "可达" : "不可达"));
        if (!serverReachable) {
            Log.e("LocationService", "✗ 服务器不可达，跳过上传");
            return;
        }
        
        long currentTime = System.currentTimeMillis();
        // 放宽上传条件：只要有数据就上传，不限制时间间隔和队列大小
        // 但添加最小间隔保护，避免过于频繁（至少5秒）
        if (currentTime - lastUploadTime < 5000) {
            Log.d("LocationService", "上传间隔太短（<5秒），跳过上传");
            return;
        }
        
        Log.d("LocationService", "满足上传条件，准备上传 " + locationQueue.size() + " 条数据");
        
        // 管理队列大小，防止溢出
        if (locationQueue.size() > MAX_QUEUE_SIZE) {
            Log.w("LocationService", "队列大小超过限制，删除 oldest 数据");
            int removeCount = locationQueue.size() - MAX_QUEUE_SIZE;
            locationQueue.subList(0, removeCount).clear();
        }
        
        lastUploadTime = currentTime;
        Log.d("LocationService", "开始上传位置数据，队列大小: " + locationQueue.size());

        // 实现分批上传
        uploadLocationsInBatches();
    }
    
    // 分批上传方法
    private void uploadLocationsInBatches() {
        // 根据网络类型确定批处理大小
        int networkType = getNetworkType();
        int batchSize;
        if (networkType == 2) { // WiFi
            batchSize = BATCH_SIZES[2]; // 10条
        } else if (networkType == 1) { // 移动网络
            batchSize = BATCH_SIZES[1]; // 5条
        } else { // 其他网络
            batchSize = BATCH_SIZES[0]; // 2条
        }
        Log.d("LocationService", "网络类型: " + networkType + ", 批处理大小: " + batchSize);
        
        if (locationQueue.size() <= batchSize) {
            // 数据量小于等于批大小，直接上传
            uploadSingleBatch(new ArrayList<>(locationQueue));
        } else {
            // 数据量大于批大小，分批上传
            Log.d("LocationService", "数据量较大，开始分批上传，共 " + locationQueue.size() + " 条数据");
            
            for (int i = 0; i < locationQueue.size(); i += batchSize) {
                final int endIndex = Math.min(i + batchSize, locationQueue.size());
                final List<Map<String, Object>> batch = new ArrayList<>(locationQueue.subList(i, endIndex));
                
                // 延迟上传，避免请求过于集中
                final int finalI = i;
                final int finalBatchSize = batchSize;
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        Log.d("LocationService", "上传第 " + (finalI / finalBatchSize + 1) + " 批数据，数量: " + batch.size());
                        uploadSingleBatch(batch);
                    }
                }, (i / batchSize) * 1000); // 每批延迟1秒
            }
        }
    }
    
    // 上传单个批次
    private void uploadSingleBatch(final List<Map<String, Object>> batch) {
        if (batch.isEmpty()) {
            return;
        }
        
        // 增加上传尝试计数
        uploadAttemptCount++;
        
        // 创建批量上传数据
        Map<String, Object> batchData = new HashMap<>();
        batchData.put("locations", batch);

        String json = gson.toJson(batchData);
        
        try {
            // 直接发送非加密数据
            String baseUrl = getServerBaseUrl();
            RequestBody body = RequestBody.create(json, MediaType.parse("application/json"));
            Request request = new Request.Builder()
                    .url(baseUrl + "/api/locations/upload/batch")
                    .post(body)
                    .build();

            Log.d("LocationService", "【uploadSingleBatch】发送HTTP请求到: " + baseUrl + "/api/locations/upload/batch");
            Log.d("LocationService", "请求数据: " + json);
            
            httpClient.newCall(request).enqueue(new okhttp3.Callback() {
                @Override
                public void onFailure(okhttp3.Call call, IOException e) {
                    Log.e("LocationService", "✗ 批量上传位置失败: " + e.getMessage());
                    Log.e("LocationService", "错误详情: " + e.toString());
                    // 计算上传成功率
                    double successRate = uploadAttemptCount > 0 ? (double) uploadSuccessCount / uploadAttemptCount * 100 : 0;
                    Log.d("LocationService", "上传成功率: " + String.format("%.2f%%", successRate));
                    // 添加重试逻辑
                    retryUpload(batch, 1);
                }

                @Override
                public void onResponse(okhttp3.Call call, Response response) throws IOException {
                    String responseBody = response.body() != null ? response.body().string() : "null";
                    if (response.isSuccessful()) {
                        // 增加成功计数
                        uploadSuccessCount++;
                        // 计算上传成功率
                        double successRate = (double) uploadSuccessCount / uploadAttemptCount * 100;
                        Log.d("LocationService", "✓ 批量位置上传成功!");
                        Log.d("LocationService", "  - 上传数量: " + batch.size());
                        Log.d("LocationService", "  - 成功率: " + String.format("%.2f%%", successRate));
                        Log.d("LocationService", "  - 服务器响应: " + responseBody);
                        // 从队列中移除已上传的数据
                        locationQueue.removeAll(batch);
                        Log.d("LocationService", "  - 队列剩余: " + locationQueue.size());
                    } else {
                        Log.e("LocationService", "✗ 批量上传位置失败!");
                        Log.e("LocationService", "  - HTTP状态码: " + response.code());
                        Log.e("LocationService", "  - 服务器响应: " + responseBody);
                        // 计算上传成功率
                        double successRate = uploadAttemptCount > 0 ? (double) uploadSuccessCount / uploadAttemptCount * 100 : 0;
                        Log.d("LocationService", "  - 上传成功率: " + String.format("%.2f%%", successRate));
                        // 添加重试逻辑
                        retryUpload(batch, 1);
                    }
                }
            });
        } catch (Exception e) {
            Log.e("LocationService", "上传失败: " + e.getMessage());
        }
    }
    
    // 重试上传方法
    private void retryUpload(final List<Map<String, Object>> locations, final int retryCount) {
        if (retryCount > 3) {
            Log.e("LocationService", "重试次数超过限制，放弃上传");
            return;
        }
        
        Log.d("LocationService", "第 " + retryCount + " 次重试上传");
        
        // 根据网络类型和重试次数调整延迟时间
        int networkType = getNetworkType();
        long baseDelayMs;
        if (networkType == 2) { // WiFi
            baseDelayMs = 5000; // 5秒
        } else if (networkType == 1) { // 移动网络
            baseDelayMs = 8000; // 8秒
        } else { // 其他网络
            baseDelayMs = 12000; // 12秒
        }
        
        // 指数退避策略
        long delayMs = baseDelayMs * (1 << (retryCount - 1));
        Log.d("LocationService", "网络类型: " + networkType + ", 延迟 " + (delayMs/1000) + " 秒后重试");
        
        // 延迟后重试
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                // 再次检查网络状态
                if (!isNetworkAvailable() || !isServerReachable()) {
                    Log.d("LocationService", "网络或服务器不可达，取消重试");
                    return;
                }
                
                try {
                    Map<String, Object> batchData = new HashMap<>();
                    batchData.put("locations", locations);
                    String json = gson.toJson(batchData);
                    
                    // 直接发送非加密数据
                    String baseUrl = getServerBaseUrl();
                    RequestBody body = RequestBody.create(json, MediaType.parse("application/json"));
                    Request request = new Request.Builder()
                            .url(baseUrl + "/api/locations/upload/batch")
                            .post(body)
                            .build();

                    httpClient.newCall(request).enqueue(new okhttp3.Callback() {
                        @Override
                        public void onFailure(okhttp3.Call call, IOException e) {
                            Log.e("LocationService", "重试上传失败: " + e.getMessage());
                            // 计算上传成功率
                            double successRate = uploadAttemptCount > 0 ? (double) uploadSuccessCount / uploadAttemptCount * 100 : 0;
                            Log.d("LocationService", "上传成功率: " + String.format("%.2f%%", successRate));
                            // 继续重试
                            retryUpload(locations, retryCount + 1);
                        }

                        @Override
                        public void onResponse(okhttp3.Call call, Response response) throws IOException {
                            if (response.isSuccessful()) {
                                // 增加成功计数
                                uploadSuccessCount++;
                                // 计算上传成功率
                                double successRate = (double) uploadSuccessCount / uploadAttemptCount * 100;
                                Log.d("LocationService", "重试上传成功, 成功率: " + String.format("%.2f%%", successRate));
                                locationQueue.removeAll(locations);
                            } else {
                                Log.e("LocationService", "重试上传失败: " + response.code());
                                // 计算上传成功率
                                double successRate = uploadAttemptCount > 0 ? (double) uploadSuccessCount / uploadAttemptCount * 100 : 0;
                                Log.d("LocationService", "上传成功率: " + String.format("%.2f%%", successRate));
                                // 继续重试
                                retryUpload(locations, retryCount + 1);
                            }
                        }
                    });
                } catch (Exception e) {
                    Log.e("LocationService", "重试上传失败: " + e.getMessage());
                }
            }
        }, delayMs);
    }
    
    private String encrypt(String data) throws Exception {
        SecretKeySpec keySpec = new SecretKeySpec(ENCRYPTION_KEY.getBytes(), "AES");
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, keySpec);
        byte[] encrypted = cipher.doFinal(data.getBytes());
        return android.util.Base64.encodeToString(encrypted, android.util.Base64.NO_WRAP);
    }
    
    private String decrypt(String encryptedData) throws Exception {
        SecretKeySpec keySpec = new SecretKeySpec(ENCRYPTION_KEY.getBytes(), "AES");
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, keySpec);
        byte[] decoded = android.util.Base64.decode(encryptedData, android.util.Base64.NO_WRAP);
        byte[] decrypted = cipher.doFinal(decoded);
        return new String(decrypted);
    }

    @Override
    public void onLocationChanged(Location location) {
        handleNewLocation(location);
    }

    @Override
    public void onStatusChanged(String provider, int status, Bundle extras) {}

    @Override
    public void onProviderEnabled(String provider) {}

    @Override
    public void onProviderDisabled(String provider) {}

    @Override
    public void onDestroy() {
        stopLocationUpdates();
        stopUploading();
        super.onDestroy();
    }
}