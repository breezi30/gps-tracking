package com.gpstracking.app.data.repository;

import android.util.Log;

import com.gpstracking.app.config.AppConfig;
import com.gpstracking.app.data.model.LocationData;
import com.gpstracking.app.data.util.EncryptionUtil;
import com.gpstracking.app.data.util.NetworkUtil;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * 远程数据仓库
 */
public class RemoteRepository {
    private static final String TAG = "RemoteRepository";
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    
    private OkHttpClient client;
    
    public RemoteRepository() {
        client = NetworkUtil.createOkHttpClient();
    }
    
    /**
     * 上传单条位置数据
     */
    public boolean uploadLocation(LocationData location, String serverUrl) {
        try {
            // 创建请求数据
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("deviceId", location.getDeviceId());
            jsonObject.put("latitude", location.getLatitude());
            jsonObject.put("longitude", location.getLongitude());
            jsonObject.put("timestamp", location.getTimestamp());
            jsonObject.put("accuracy", location.getAccuracy());
            jsonObject.put("speed", location.getSpeed());
            jsonObject.put("altitude", location.getAltitude());
            
            String json = jsonObject.toString();
            Log.d(TAG, "上传单条位置数据: " + json);
            
            // 创建请求体
            RequestBody body = RequestBody.create(json, JSON);
            
            // 创建请求
            Request request = new Request.Builder()
                    .url(serverUrl + "/api/locations/upload")
                    .post(body)
                    .build();
            
            // 发送请求
            Response response = client.newCall(request).execute();
            
            if (response.isSuccessful()) {
                Log.d(TAG, "上传成功: " + response.body().string());
                return true;
            } else {
                Log.e(TAG, "上传失败: " + response.code() + " " + response.message());
                return false;
            }
        } catch (JSONException | IOException e) {
            e.printStackTrace();
            Log.e(TAG, "上传异常: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * 批量上传位置数据
     */
    public boolean uploadBatchLocations(List<LocationData> locations, String serverUrl) {
        try {
            // 创建请求数据
            JSONObject jsonObject = new JSONObject();
            JSONArray locationsArray = new JSONArray();
            
            for (LocationData location : locations) {
                JSONObject locationObject = new JSONObject();
                locationObject.put("deviceId", location.getDeviceId());
                locationObject.put("latitude", location.getLatitude());
                locationObject.put("longitude", location.getLongitude());
                locationObject.put("timestamp", location.getTimestamp());
                locationObject.put("accuracy", location.getAccuracy());
                locationObject.put("speed", location.getSpeed());
                locationObject.put("altitude", location.getAltitude());
                locationsArray.put(locationObject);
            }
            
            jsonObject.put("locations", locationsArray);
            String json = jsonObject.toString();
            Log.d(TAG, "批量上传位置数据: " + json);
            
            // 创建请求体
            RequestBody body = RequestBody.create(json, JSON);
            
            // 创建请求
            Request request = new Request.Builder()
                    .url(serverUrl + "/api/locations/upload/batch")
                    .post(body)
                    .build();
            
            // 发送请求
            Response response = client.newCall(request).execute();
            
            if (response.isSuccessful()) {
                Log.d(TAG, "批量上传成功: " + response.body().string());
                return true;
            } else {
                Log.e(TAG, "批量上传失败: " + response.code() + " " + response.message());
                return false;
            }
        } catch (JSONException | IOException e) {
            e.printStackTrace();
            Log.e(TAG, "批量上传异常: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * 检查服务器健康状态
     */
    public boolean checkServerHealth(String serverUrl) {
        try {
            Request request = new Request.Builder()
                    .url(serverUrl + "/health")
                    .get()
                    .build();
            
            Response response = client.newCall(request).execute();
            return response.isSuccessful();
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * 重试上传
     */
    public boolean retryUpload(LocationData location, String serverUrl, int retryCount) {
        for (int i = 0; i < retryCount; i++) {
            Log.d(TAG, "第 " + (i + 1) + " 次重试上传");
            if (uploadLocation(location, serverUrl)) {
                return true;
            }
            
            // 等待一段时间后重试
            try {
                Thread.sleep(AppConfig.RETRY_DELAY);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        return false;
    }
    
    /**
     * 重试批量上传
     */
    public boolean retryBatchUpload(List<LocationData> locations, String serverUrl, int retryCount) {
        for (int i = 0; i < retryCount; i++) {
            Log.d(TAG, "第 " + (i + 1) + " 次重试批量上传");
            if (uploadBatchLocations(locations, serverUrl)) {
                return true;
            }
            
            // 等待一段时间后重试
            try {
                Thread.sleep(AppConfig.RETRY_DELAY);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        return false;
    }
}
