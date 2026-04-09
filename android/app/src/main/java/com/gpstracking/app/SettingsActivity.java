package com.gpstracking.app;

import android.Manifest;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.IBinder;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.UUID;

public class SettingsActivity extends AppCompatActivity {

    private static final int REQUEST_LOCATION_PERMISSIONS = 1001;
    private EditText uploadIntervalEdit;
    private EditText serverUrlEdit;
    private TextView deviceIdText;
    private Button saveIntervalButton;
    private Button saveServerUrlButton;
    private Button resetDeviceIdButton;
    private Button checkPermissionsButton;
    private SharedPreferences sharedPreferences;
    private LocationService locationService;
    private boolean isServiceBound = false;
    
    private ServiceConnection serviceConnection = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            LocationService.LocalBinder binder = (LocationService.LocalBinder) service;
            locationService = binder.getService();
            isServiceBound = true;
        }
        
        @Override
        public void onServiceDisconnected(ComponentName name) {
            locationService = null;
            isServiceBound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        sharedPreferences = getSharedPreferences("AppSettings", MODE_PRIVATE);

        serverUrlEdit = findViewById(R.id.server_url_edit);
        uploadIntervalEdit = findViewById(R.id.upload_interval_edit);
        deviceIdText = findViewById(R.id.device_id_text);
        saveServerUrlButton = findViewById(R.id.save_server_url_button);
        saveIntervalButton = findViewById(R.id.save_interval_button);
        resetDeviceIdButton = findViewById(R.id.reset_device_id_button);
        checkPermissionsButton = findViewById(R.id.check_permissions_button);

        // 绑定服务
        Intent serviceIntent = new Intent(this, LocationService.class);
        bindService(serviceIntent, serviceConnection, BIND_AUTO_CREATE);

        // 加载当前设置
        loadSettings();

        // 保存服务器地址
        saveServerUrlButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String serverUrl = serverUrlEdit.getText().toString();
                if (!TextUtils.isEmpty(serverUrl)) {
                    // 验证URL格式
                    if (serverUrl.startsWith("http://") || serverUrl.startsWith("https://")) {
                        saveServerUrl(serverUrl);
                        Toast.makeText(SettingsActivity.this, "服务器地址已保存", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(SettingsActivity.this, "请输入有效的URL（以http://或https://开头）", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(SettingsActivity.this, "请输入服务器地址", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // 保存上传频率
        saveIntervalButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String intervalStr = uploadIntervalEdit.getText().toString();
                if (!TextUtils.isEmpty(intervalStr)) {
                    int intervalMinutes = Integer.parseInt(intervalStr);
                    if (intervalMinutes > 0) {
                        saveUploadInterval(intervalMinutes);
                        
                        // 如果服务已绑定，立即更新上传频率
                        if (isServiceBound && locationService != null) {
                            locationService.updateUploadInterval(intervalMinutes);
                        }
                        
                        Toast.makeText(SettingsActivity.this, "上传频率已保存", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(SettingsActivity.this, "请输入大于0的数值", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(SettingsActivity.this, "请输入上传频率", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // 重置设备ID
        resetDeviceIdButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetDeviceId();
                Toast.makeText(SettingsActivity.this, "设备ID已重置", Toast.LENGTH_SHORT).show();
            }
        });

        // 检查权限
        checkPermissionsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkLocationPermissions();
            }
        });
    }

    private void loadSettings() {
        // 加载服务器地址
        String defaultServerUrl = "http://144.202.124.80:3000";
        String serverUrl = sharedPreferences.getString("serverUrl", defaultServerUrl);
        serverUrlEdit.setText(serverUrl);

        // 加载上传频率
        int defaultInterval = 5; // 默认5分钟
        int interval = sharedPreferences.getInt("uploadInterval", defaultInterval);
        uploadIntervalEdit.setText(String.valueOf(interval));

        // 加载设备ID
        String deviceId = getAppDeviceId();
        deviceIdText.setText(deviceId);
    }

    private void saveServerUrl(String serverUrl) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString("serverUrl", serverUrl);
        editor.apply();
    }

    private void saveUploadInterval(int minutes) {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putInt("uploadInterval", minutes);
        editor.apply();
    }

    private String getAppDeviceId() {
        String deviceId = sharedPreferences.getString("deviceId", null);
        if (deviceId == null) {
            deviceId = UUID.randomUUID().toString();
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putString("deviceId", deviceId);
            editor.apply();
        }
        return deviceId;
    }

    private void resetDeviceId() {
        String newDeviceId = UUID.randomUUID().toString();
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString("deviceId", newDeviceId);
        editor.apply();
        deviceIdText.setText(newDeviceId);
        
        // 如果服务已绑定，立即更新设备ID
        if (isServiceBound && locationService != null) {
            locationService.updateDeviceId(newDeviceId);
        }
    }

    private void checkLocationPermissions() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "权限已全部授予", Toast.LENGTH_SHORT).show();
            } else {
                requestLocationPermissions();
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "权限已授予", Toast.LENGTH_SHORT).show();
            } else {
                requestLocationPermissions();
            }
        }
    }

    private void requestLocationPermissions() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_BACKGROUND_LOCATION},
                    REQUEST_LOCATION_PERMISSIONS);
        } else {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    REQUEST_LOCATION_PERMISSIONS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_LOCATION_PERMISSIONS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    if (grantResults[1] == PackageManager.PERMISSION_GRANTED) {
                        Toast.makeText(this, "所有权限已授予", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "需要后台位置权限才能在后台持续定位", Toast.LENGTH_LONG).show();
                    }
                } else {
                    Toast.makeText(this, "权限已授予", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "需要位置权限才能进行定位", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        // 返回到主界面
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        finish();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        // 解绑服务
        if (isServiceBound) {
            unbindService(serviceConnection);
            isServiceBound = false;
        }
    }
}