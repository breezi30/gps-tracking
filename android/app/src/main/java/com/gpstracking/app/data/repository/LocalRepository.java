package com.gpstracking.app.data.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.gpstracking.app.data.model.LocationData;
import com.gpstracking.app.data.util.EncryptionUtil;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 本地数据仓库
 */
public class LocalRepository {
    private static final String PREF_NAME = "GPS_Tracking_Prefs";
    private static final String KEY_DEVICE_ID = "deviceId";
    private static final String KEY_LOCATION_QUEUE = "locationQueue";
    private static final String KEY_SERVER_URL = "serverUrl";
    
    private SharedPreferences sharedPreferences;
    
    public LocalRepository(Context context) {
        sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }
    
    /**
     * 保存设备ID
     */
    public void saveDeviceId(String deviceId) {
        sharedPreferences.edit().putString(KEY_DEVICE_ID, deviceId).apply();
    }
    
    /**
     * 获取设备ID
     */
    public String getDeviceId() {
        return sharedPreferences.getString(KEY_DEVICE_ID, null);
    }
    
    /**
     * 保存服务器地址
     */
    public void saveServerUrl(String serverUrl) {
        sharedPreferences.edit().putString(KEY_SERVER_URL, serverUrl).apply();
    }
    
    /**
     * 获取服务器地址
     */
    public String getServerUrl() {
        return sharedPreferences.getString(KEY_SERVER_URL, null);
    }
    
    /**
     * 保存位置数据到队列
     */
    public void saveLocationQueue(List<LocationData> locations) {
        try {
            JSONArray jsonArray = new JSONArray();
            for (LocationData location : locations) {
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("deviceId", location.getDeviceId());
                jsonObject.put("latitude", location.getLatitude());
                jsonObject.put("longitude", location.getLongitude());
                jsonObject.put("timestamp", location.getTimestamp());
                jsonObject.put("accuracy", location.getAccuracy());
                jsonObject.put("speed", location.getSpeed());
                jsonObject.put("altitude", location.getAltitude());
                jsonArray.put(jsonObject);
            }
            String encryptedData = EncryptionUtil.encrypt(jsonArray.toString());
            sharedPreferences.edit().putString(KEY_LOCATION_QUEUE, encryptedData).apply();
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }
    
    /**
     * 获取位置数据队列
     */
    public List<LocationData> getLocationQueue() {
        List<LocationData> locations = new ArrayList<>();
        try {
            String encryptedData = sharedPreferences.getString(KEY_LOCATION_QUEUE, "");
            if (!encryptedData.isEmpty()) {
                String jsonData = EncryptionUtil.decrypt(encryptedData);
                JSONArray jsonArray = new JSONArray(jsonData);
                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject jsonObject = jsonArray.getJSONObject(i);
                    LocationData location = new LocationData(
                            jsonObject.getString("deviceId"),
                            jsonObject.getDouble("latitude"),
                            jsonObject.getDouble("longitude"),
                            jsonObject.getLong("timestamp"),
                            (float) jsonObject.getDouble("accuracy"),
                            (float) jsonObject.getDouble("speed"),
                            jsonObject.getDouble("altitude")
                    );
                    locations.add(location);
                }
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return locations;
    }
    
    /**
     * 清空位置数据队列
     */
    public void clearLocationQueue() {
        sharedPreferences.edit().remove(KEY_LOCATION_QUEUE).apply();
    }
    
    /**
     * 保存键值对
     */
    public void saveString(String key, String value) {
        sharedPreferences.edit().putString(key, value).apply();
    }
    
    /**
     * 获取字符串
     */
    public String getString(String key, String defaultValue) {
        return sharedPreferences.getString(key, defaultValue);
    }
    
    /**
     * 保存布尔值
     */
    public void saveBoolean(String key, boolean value) {
        sharedPreferences.edit().putBoolean(key, value).apply();
    }
    
    /**
     * 获取布尔值
     */
    public boolean getBoolean(String key, boolean defaultValue) {
        return sharedPreferences.getBoolean(key, defaultValue);
    }
    
    /**
     * 保存整数
     */
    public void saveInt(String key, int value) {
        sharedPreferences.edit().putInt(key, value).apply();
    }
    
    /**
     * 获取整数
     */
    public int getInt(String key, int defaultValue) {
        return sharedPreferences.getInt(key, defaultValue);
    }
    
    /**
     * 保存长整数
     */
    public void saveLong(String key, long value) {
        sharedPreferences.edit().putLong(key, value).apply();
    }
    
    /**
     * 获取长整数
     */
    public long getLong(String key, long defaultValue) {
        return sharedPreferences.getLong(key, defaultValue);
    }
}
