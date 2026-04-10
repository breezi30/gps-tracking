package com.gpstracking.app.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.gpstracking.app.data.model.LocationData;
import com.gpstracking.app.data.repository.LocalRepository;
import com.gpstracking.app.data.repository.RemoteRepository;
import com.gpstracking.app.data.util.NetworkUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;
import java.util.UUID;

/**
 * 位置服务
 */
public class LocationService extends Service {
    private static final String TAG = "LocationService";
    private static final String CHANNEL_ID = "location_service_channel";
    private static final int NOTIFICATION_ID = 1;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationRequest locationRequest;
    private LocationCallback locationCallback;
    private LocalRepository localRepository;
    private RemoteRepository remoteRepository;
    private Timer uploadTimer;
    private String deviceId;

    private final IBinder binder = new LocalBinder();

    public class LocalBinder extends Binder {
        public LocationService getService() {
            return LocationService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "LocationService onCreate");

        // 初始化
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        localRepository = new LocalRepository(this);
        String serverUrl = localRepository.getServerUrl();
        remoteRepository = new RemoteRepository(serverUrl);

        // 获取或生成设备ID
        deviceId = localRepository.getDeviceId();
        if (deviceId == null) {
            deviceId = UUID.randomUUID().toString();
            localRepository.saveDeviceId(deviceId);
        }

        // 创建通知渠道
        createNotificationChannel();

        // 启动前台服务
        startForeground(NOTIFICATION_ID, createNotification());

        // 配置位置请求 - 智能位置更新策略
        locationRequest = new LocationRequest.Builder(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                10000 // 默认10秒更新一次
        ).setMinUpdateIntervalMillis(5000) // 最小5秒更新一次
                .setMinUpdateDistanceMeters(10) // 移动10米才更新
                .build();

        // 配置位置回调
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                for (Location location : locationResult.getLocations()) {
                    handleLocation(location);
                }
            }
        };

        // 启动位置更新
        startLocationUpdates();

        // 启动上传定时器
        startUploadTimer();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "LocationService onStartCommand");
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "LocationService onDestroy");

        // 停止位置更新
        stopLocationUpdates();

        // 停止上传定时器
        stopUploadTimer();
    }

    /**
     * 启动位置更新
     */
    private void startLocationUpdates() {
        try {
            fusedLocationClient.requestLocationUpdates(
                    locationRequest,
                    locationCallback,
                    Looper.getMainLooper()
            );
            Log.d(TAG, "位置更新已启动");
        } catch (SecurityException e) {
            Log.e(TAG, "位置权限被拒绝", e);
        }
    }

    /**
     * 停止位置更新
     */
    private void stopLocationUpdates() {
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
            Log.d(TAG, "位置更新已停止");
        }
    }

    /**
     * 处理位置数据
     * @param location 位置
     */
    private void handleLocation(Location location) {
        // 创建位置数据
        LocationData locationData = new LocationData(
                deviceId,
                location.getLatitude(),
                location.getLongitude(),
                location.getAltitude(),
                location.getSpeed(),
                location.getAccuracy()
        );

        // 保存到本地
        localRepository.saveLocation(locationData);
        Log.d(TAG, "位置数据已保存到本地: " + locationData.toString());
    }

    /**
     * 启动上传定时器
     */
    private void startUploadTimer() {
        uploadTimer = new Timer();
        uploadTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                uploadLocations();
            }
        }, 0, 30000); // 每30秒上传一次
    }

    /**
     * 停止上传定时器
     */
    private void stopUploadTimer() {
        if (uploadTimer != null) {
            uploadTimer.cancel();
            uploadTimer = null;
            Log.d(TAG, "上传定时器已停止");
        }
    }

    /**
     * 上传位置数据
     */
    private void uploadLocations() {
        // 检查网络连接
        if (!NetworkUtil.isNetworkConnected(this)) {
            Log.d(TAG, "网络未连接，跳过上传");
            return;
        }

        // 获取本地位置数据
        List<LocationData> locations = localRepository.getLocations();
        if (locations.isEmpty()) {
            Log.d(TAG, "没有待上传的位置数据");
            return;
        }

        // 批量上传
        try {
            Log.d(TAG, "开始上传 " + locations.size() + " 条位置数据");
            String response = remoteRepository.uploadBatchLocations(locations);
            Log.d(TAG, "上传成功: " + response);

            // 清空本地数据
            localRepository.clearLocations();
            Log.d(TAG, "本地位置数据已清空");
        } catch (Exception e) {
            Log.e(TAG, "上传失败", e);
        }
    }

    /**
     * 手动触发上传
     */
    public void uploadNow() {
        uploadLocations();
    }

    /**
     * 创建通知渠道
     */
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "位置服务",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("GPS 位置追踪服务");
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }

    /**
     * 创建通知
     * @return 通知
     */
    private Notification createNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("GPS 位置追踪")
                .setContentText("正在追踪设备位置")
                .setSmallIcon(android.R.drawable.ic_menu_mylocation)
                .setOngoing(true)
                .build();
    }
}