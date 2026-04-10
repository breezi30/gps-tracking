package com.gpstracking.app.data.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.gpstracking.app.data.model.LocationData;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * 本地数据仓库
 */
public class LocalRepository {
    private static final String PREF_NAME = "gps_tracking_prefs";
    private static final String KEY_LOCATIONS = "locations";
    private static final String KEY_DEVICE_ID = "device_id";
    private static final String KEY_SERVER_URL = "server_url";
    private static final int MAX_QUEUE_SIZE = 1000;

    private SharedPreferences sharedPreferences;
    private Gson gson;

    public LocalRepository(Context context) {
        this.sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        this.gson = new Gson();
    }

    /**
     * 保存位置数据到本地
     * @param locationData 位置数据
     */
    public void saveLocation(LocationData locationData) {
        List<LocationData> locations = getLocations();
        locations.add(locationData);

        // 限制队列大小
        if (locations.size() > MAX_QUEUE_SIZE) {
            locations = locations.subList(locations.size() - MAX_QUEUE_SIZE, locations.size());
        }

        String json = gson.toJson(locations);
        sharedPreferences.edit().putString(KEY_LOCATIONS, json).apply();
    }

    /**
     * 批量保存位置数据到本地
     * @param locations 位置数据列表
     */
    public void saveLocations(List<LocationData> locations) {
        List<LocationData> existingLocations = getLocations();
        existingLocations.addAll(locations);

        // 限制队列大小
        if (existingLocations.size() > MAX_QUEUE_SIZE) {
            existingLocations = existingLocations.subList(existingLocations.size() - MAX_QUEUE_SIZE, existingLocations.size());
        }

        String json = gson.toJson(existingLocations);
        sharedPreferences.edit().putString(KEY_LOCATIONS, json).apply();
    }

    /**
     * 获取本地存储的位置数据
     * @return 位置数据列表
     */
    public List<LocationData> getLocations() {
        String json = sharedPreferences.getString(KEY_LOCATIONS, "");
        if (json.isEmpty()) {
            return new ArrayList<>();
        }

        Type type = new TypeToken<List<LocationData>>() {}.getType();
        return gson.fromJson(json, type);
    }

    /**
     * 清除本地存储的位置数据
     */
    public void clearLocations() {
        sharedPreferences.edit().remove(KEY_LOCATIONS).apply();
    }

    /**
     * 保存设备ID
     * @param deviceId 设备ID
     */
    public void saveDeviceId(String deviceId) {
        sharedPreferences.edit().putString(KEY_DEVICE_ID, deviceId).apply();
    }

    /**
     * 获取设备ID
     * @return 设备ID
     */
    public String getDeviceId() {
        return sharedPreferences.getString(KEY_DEVICE_ID, null);
    }

    /**
     * 保存服务器URL
     * @param serverUrl 服务器URL
     */
    public void saveServerUrl(String serverUrl) {
        sharedPreferences.edit().putString(KEY_SERVER_URL, serverUrl).apply();
    }

    /**
     * 获取服务器URL
     * @return 服务器URL
     */
    public String getServerUrl() {
        return sharedPreferences.getString(KEY_SERVER_URL, "http://localhost:3000");
    }
}