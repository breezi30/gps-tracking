package com.gpstracking.app.service;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.gpstracking.app.MainActivity;
import com.gpstracking.app.config.AppConfig;
import com.gpstracking.app.data.model.LocationData;
import com.gpstracking.app.data.repository.LocalRepository;
import com.gpstracking.app.data.repository.RemoteRepository;
import com.gpstracking.app.data.util.NetworkUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 位置服务
 */
public class LocationService extends Service {
    private static final String TAG = "LocationService";
    private static final String CHANNEL_ID = "GPS_Tracking_Channel";
    
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private LocationRequest locationRequest;
    private Location lastLocation;
    
    private LocalRepository localRepository;
    private RemoteRepository remoteRepository;
    
    private String deviceId;
    private String serverUrl;
    
    private List<LocationData> locationQueue;
    private boolean isTracking = false;
    
    private final IBinder binder = new LocalBinder();
    
    public class LocalBinder extends Binder {
        public LocationService getService() {
            return LocationService.this;
        }
    }
    
    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }
    
    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "服务创建");
        
        // 初始化仓库
        localRepository = new LocalRepository(this);
        remoteRepository = new RemoteRepository();
        
        // 初始化设备ID
        deviceId = localRepository.getDeviceId();
        if (deviceId == null) {
            deviceId = UUID.randomUUID().toString();
            localRepository.saveDeviceId(deviceId);
            Log.d(TAG, "生成新设备ID: " + deviceId);
        } else {
            Log.d(TAG, "使用现有设备ID: " + deviceId);
        }
        
        // 初始化服务器地址
        serverUrl = localRepository.getServerUrl();
        if (serverUrl == null) {
            serverUrl = AppConfig.DEFAULT_SERVER_URL;
            localRepository.saveServerUrl(serverUrl);
        }
        
        // 初始化位置队列
        locationQueue = localRepository.getLocationQueue();
        if (locationQueue == null) {
            locationQueue = new ArrayList<>();
        }
        
        // 初始化 FusedLocationProviderClient
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        
        // 创建通知渠道
        createNotificationChannel();
        
        // 启动前台服务
        startForeground(1, createNotification());
    }
    
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "服务启动");
        startTracking();
        return START_STICKY;
    }
    
    /**
     * 开始位置追踪
     */
    public void startTracking() {
        if (isTracking) {
            Log.d(TAG, "已经在追踪中");
            return;
        }
        
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "没有位置权限");
            return;
        }
        
        // 创建位置请求
        locationRequest = LocationRequest.Builder(
                Priority.PRIORITY_HIGH_ACCURACY, 
                AppConfig.DEFAULT_LOCATION_INTERVAL
        )
        .setMinUpdateDistanceMeters(AppConfig.DEFAULT_LOCATION_DISTANCE)
        .build();
        
        // 创建位置回调
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult == null) {
                    return;
                }
                
                for (Location location : locationResult.getLocations()) {
                    handleLocation(location);
                }
            }
        };
        
        // 请求位置更新
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, null);
        isTracking = true;
        Log.d(TAG, "开始位置追踪");
    }
    
    /**
     * 停止位置追踪
     */
    public void stopTracking() {
        if (!isTracking) {
            Log.d(TAG, "已经停止追踪");
            return;
        }
        
        fusedLocationClient.removeLocationUpdates(locationCallback);
        isTracking = false;
        Log.d(TAG, "停止位置追踪");
    }
    
    /**
     * 处理位置数据
     */
    private void handleLocation(Location location) {
        if (location == null) {
            return;
        }
        
        // 检查位置是否有效
        if (location.getAccuracy() > 100) {
            Log.d(TAG, "位置精度太低，忽略");
            return;
        }
        
        // 检查位置是否变化
        if (lastLocation != null) {
            float distance = location.distanceTo(lastLocation);
            if (distance < AppConfig.MIN_LOCATION_CHANGE) {
                Log.d(TAG, "位置变化太小，忽略");
                return;
            }
        }
        
        // 更新最后位置
        lastLocation = location;
        
        // 创建位置数据
        LocationData locationData = new LocationData(
                deviceId,
                location.getLatitude(),
                location.getLongitude(),
                System.currentTimeMillis(),
                location.getAccuracy(),
                location.getSpeed(),
                location.getAltitude()
        );
        
        Log.d(TAG, "获取到新位置: " + locationData);
        
        // 添加到队列
        locationQueue.add(locationData);
        
        // 限制队列大小
        if (locationQueue.size() > AppConfig.MAX_QUEUE_SIZE) {
            locationQueue = locationQueue.subList(locationQueue.size() - AppConfig.MAX_QUEUE_SIZE, locationQueue.size());
        }
        
        // 保存到本地
        localRepository.saveLocationQueue(locationQueue);
        
        // 尝试上传
        tryUpload();
    }
    
    /**
     * 尝试上传数据
     */
    private void tryUpload() {
        // 检查网络状态
        if (!NetworkUtil.isNetworkAvailable(this)) {
            Log.d(TAG, "网络不可用，跳过上传");
            return;
        }
        
        // 检查队列大小
        if (locationQueue.isEmpty()) {
            Log.d(TAG, "队列为空，跳过上传");
            return;
        }
        
        // 检查服务器地址
        if (serverUrl == null) {
            serverUrl = AppConfig.DEFAULT_SERVER_URL;
            localRepository.saveServerUrl(serverUrl);
        }
        
        // 批量上传
        new Thread(() -> {
            int batchSize = NetworkUtil.getBatchSize(NetworkUtil.getNetworkType(this));
            
            while (!locationQueue.isEmpty()) {
                List<LocationData> batch = new ArrayList<>();
                int count = Math.min(batchSize, locationQueue.size());
                
                for (int i = 0; i < count; i++) {
                    batch.add(locationQueue.remove(0));
                }
                
                boolean success = remoteRepository.uploadBatchLocations(batch, serverUrl);
                if (success) {
                    Log.d(TAG, "批量上传成功，数量: " + batch.size());
                    // 保存更新后的队列
                    localRepository.saveLocationQueue(locationQueue);
                } else {
                    Log.e(TAG, "批量上传失败，数量: " + batch.size());
                    // 重新添加到队列
                    locationQueue.addAll(0, batch);
                    localRepository.saveLocationQueue(locationQueue);
                    break;
                }
            }
        }).start();
    }
    
    /**
     * 立即上传
     */
    public void uploadNow() {
        Log.d(TAG, "立即上传请求");
        
        // 检查网络状态
        if (!NetworkUtil.isNetworkAvailable(this)) {
            Log.d(TAG, "网络不可用，无法上传");
            return;
        }
        
        // 检查队列
        if (locationQueue.isEmpty() && lastLocation == null) {
            Log.d(TAG, "无位置数据，无法上传");
            return;
        }
        
        // 创建新的位置数据（如果有当前位置）
        if (lastLocation != null) {
            LocationData locationData = new LocationData(
                    deviceId,
                    lastLocation.getLatitude(),
                    lastLocation.getLongitude(),
                    System.currentTimeMillis(),
                    lastLocation.getAccuracy(),
                    lastLocation.getSpeed(),
                    lastLocation.getAltitude()
            );
            
            // 上传单条数据
            new Thread(() -> {
                boolean success = remoteRepository.uploadLocation(locationData, serverUrl);
                if (success) {
                    Log.d(TAG, "立即上传成功");
                } else {
                    Log.e(TAG, "立即上传失败");
                }
            }).start();
        }
        
        // 尝试上传队列中的数据
        tryUpload();
    }
    
    /**
     * 创建通知渠道
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "GPS 追踪服务",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("GPS 位置追踪服务");
            
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }
    
    /**
     * 创建通知
     */
    private Notification createNotification() {
        Intent intent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);
        
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("GPS 追踪服务")
                .setContentText("正在追踪位置")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build();
    }
    
    /**
     * 获取设备ID
     */
    public String getDeviceId() {
        return deviceId;
    }
    
    /**
     * 获取服务器地址
     */
    public String getServerUrl() {
        return serverUrl;
    }
    
    /**
     * 设置服务器地址
     */
    public void setServerUrl(String url) {
        serverUrl = url;
        localRepository.saveServerUrl(url);
    }
    
    /**
     * 获取当前位置
     */
    public Location getCurrentLocation() {
        return lastLocation;
    }
    
    /**
     * 获取队列大小
     */
    public int getQueueSize() {
        return locationQueue.size();
    }
    
    /**
     * 检查是否正在追踪
     */
    public boolean isTracking() {
        return isTracking;
    }
    
    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "服务销毁");
        stopTracking();
    }
}
