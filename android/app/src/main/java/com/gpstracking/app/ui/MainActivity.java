package com.gpstracking.app.ui;

import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.IBinder;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.amap.api.location.AMapLocationClient;
import com.amap.api.location.AMapLocationClientOption;
import com.amap.api.maps.AMap;
import com.amap.api.maps.CameraUpdateFactory;
import com.amap.api.maps.MapView;
import com.amap.api.maps.model.MyLocationStyle;
import com.gpstracking.app.R;
import com.gpstracking.app.service.LocationService;

import static android.Manifest.permission.ACCESS_FINE_LOCATION;
import static android.Manifest.permission.ACCESS_COARSE_LOCATION;

/**
 * 主界面
 */
public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private static final int PERMISSION_REQUEST_CODE = 1;

    private MapView mapView;
    private AMap aMap;
    private Button startButton;
    private Button stopButton;
    private Button uploadButton;
    private Button settingsButton;
    private TextView statusTextView;
    private ImageView gpsStatusImageView;

    private LocationService locationService;
    private boolean isServiceBound = false;
    private boolean isServiceRunning = false;

    private ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            LocationService.LocalBinder binder = (LocationService.LocalBinder) service;
            locationService = binder.getService();
            isServiceBound = true;
            Log.d(TAG, "服务已绑定");
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            locationService = null;
            isServiceBound = false;
            Log.d(TAG, "服务已解绑");
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 初始化视图
        mapView = findViewById(R.id.mapView);
        startButton = findViewById(R.id.startButton);
        stopButton = findViewById(R.id.stopButton);
        uploadButton = findViewById(R.id.uploadButton);
        settingsButton = findViewById(R.id.settingsButton);
        statusTextView = findViewById(R.id.statusTextView);
        gpsStatusImageView = findViewById(R.id.gpsStatusImageView);

        // 初始化地图
        mapView.onCreate(savedInstanceState);
        initMap();

        // 检查位置权限
        checkLocationPermission();

        // 检查GPS状态
        checkGpsStatus();

        // 设置按钮点击事件
        startButton.setOnClickListener(v -> startLocationService());
        stopButton.setOnClickListener(v -> stopLocationService());
        uploadButton.setOnClickListener(v -> uploadNow());
        settingsButton.setOnClickListener(v -> openSettings());

        // 绑定服务
        bindService();
    }

    @Override
    protected void onResume() {
        super.onResume();
        mapView.onResume();
        checkGpsStatus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        mapView.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mapView.onDestroy();
        unbindService();
    }

    /**
     * 初始化地图
     */
    private void initMap() {
        if (aMap == null) {
            aMap = mapView.getMap();
        }

        // 设置地图显示模式
        aMap.setMapType(AMap.MAP_TYPE_NORMAL);

        // 显示定位蓝点
        MyLocationStyle myLocationStyle = new MyLocationStyle();
        myLocationStyle.myLocationType(MyLocationStyle.LOCATION_TYPE_SHOW);
        aMap.setMyLocationStyle(myLocationStyle);
        aMap.setMyLocationEnabled(true);

        // 设置地图中心点
        aMap.moveCamera(CameraUpdateFactory.zoomTo(15));
    }

    /**
     * 检查位置权限
     */
    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION}, PERMISSION_REQUEST_CODE);
        }
    }

    /**
     * 检查GPS状态
     */
    private void checkGpsStatus() {
        LocationManager locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        boolean isGpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        
        if (isGpsEnabled) {
            gpsStatusImageView.setImageResource(android.R.drawable.presence_online);
            statusTextView.setText("GPS 状态: 已开启");
        } else {
            gpsStatusImageView.setImageResource(android.R.drawable.presence_offline);
            statusTextView.setText("GPS 状态: 已关闭");
            Toast.makeText(this, "请开启GPS", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 启动位置服务
     */
    private void startLocationService() {
        Intent intent = new Intent(this, LocationService.class);
        startService(intent);
        isServiceRunning = true;
        updateUI();
        Toast.makeText(this, "位置服务已启动", Toast.LENGTH_SHORT).show();
    }

    /**
     * 停止位置服务
     */
    private void stopLocationService() {
        Intent intent = new Intent(this, LocationService.class);
        stopService(intent);
        isServiceRunning = false;
        updateUI();
        Toast.makeText(this, "位置服务已停止", Toast.LENGTH_SHORT).show();
    }

    /**
     * 手动触发上传
     */
    private void uploadNow() {
        if (isServiceBound && locationService != null) {
            locationService.uploadNow();
            Toast.makeText(this, "正在上传位置数据", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "服务未启动", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 打开设置界面
     */
    private void openSettings() {
        Intent intent = new Intent(this, SettingsActivity.class);
        startActivity(intent);
    }

    /**
     * 绑定服务
     */
    private void bindService() {
        Intent intent = new Intent(this, LocationService.class);
        bindService(intent, serviceConnection, BIND_AUTO_CREATE);
    }

    /**
     * 解绑服务
     */
    private void unbindService() {
        if (isServiceBound) {
            unbindService(serviceConnection);
            isServiceBound = false;
        }
    }

    /**
     * 更新UI
     */
    private void updateUI() {
        if (isServiceRunning) {
            startButton.setEnabled(false);
            stopButton.setEnabled(true);
            statusTextView.setText("服务状态: 运行中");
        } else {
            startButton.setEnabled(true);
            stopButton.setEnabled(false);
            statusTextView.setText("服务状态: 已停止");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "位置权限已授予");
            } else {
                Toast.makeText(this, "位置权限被拒绝", Toast.LENGTH_SHORT).show();
            }
        }
    }
}