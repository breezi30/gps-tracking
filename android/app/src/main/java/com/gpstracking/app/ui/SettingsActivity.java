package com.gpstracking.app.ui;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.gpstracking.app.R;
import com.gpstracking.app.data.repository.LocalRepository;

/**
 * 设置界面
 */
public class SettingsActivity extends AppCompatActivity {
    private static final String TAG = "SettingsActivity";

    private EditText serverUrlEditText;
    private Button saveButton;
    private Button cancelButton;

    private LocalRepository localRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        // 初始化视图
        serverUrlEditText = findViewById(R.id.serverUrlEditText);
        saveButton = findViewById(R.id.saveButton);
        cancelButton = findViewById(R.id.cancelButton);

        // 初始化本地仓库
        localRepository = new LocalRepository(this);

        // 加载当前服务器URL
        loadServerUrl();

        // 设置按钮点击事件
        saveButton.setOnClickListener(v -> saveSettings());
        cancelButton.setOnClickListener(v -> finish());
    }

    /**
     * 加载当前服务器URL
     */
    private void loadServerUrl() {
        String serverUrl = localRepository.getServerUrl();
        serverUrlEditText.setText(serverUrl);
        Log.d(TAG, "当前服务器URL: " + serverUrl);
    }

    /**
     * 保存设置
     */
    private void saveSettings() {
        String serverUrl = serverUrlEditText.getText().toString().trim();
        
        if (serverUrl.isEmpty()) {
            Toast.makeText(this, "服务器URL不能为空", Toast.LENGTH_SHORT).show();
            return;
        }

        // 保存服务器URL
        localRepository.saveServerUrl(serverUrl);
        Log.d(TAG, "服务器URL已保存: " + serverUrl);

        Toast.makeText(this, "设置已保存", Toast.LENGTH_SHORT).show();
        finish();
    }
}