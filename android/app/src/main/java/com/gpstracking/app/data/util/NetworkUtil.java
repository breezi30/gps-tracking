package com.gpstracking.app.data.util;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.telephony.TelephonyManager;

import com.gpstracking.app.config.AppConfig;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * 网络工具
 */
public class NetworkUtil {
    
    /**
     * 检查网络是否可用
     */
    public static boolean isNetworkAvailable(Context context) {
        ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
            return activeNetworkInfo != null && activeNetworkInfo.isConnected();
        }
        return false;
    }
    
    /**
     * 获取网络类型
     */
    public static int getNetworkType(Context context) {
        ConnectivityManager connectivityManager = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
            if (activeNetworkInfo != null) {
                switch (activeNetworkInfo.getType()) {
                    case ConnectivityManager.TYPE_WIFI:
                        return 1; // WiFi
                    case ConnectivityManager.TYPE_MOBILE:
                        TelephonyManager telephonyManager = (TelephonyManager) context.getSystemService(Context.TELEPHONY_SERVICE);
                        if (telephonyManager != null) {
                            switch (telephonyManager.getNetworkType()) {
                                case TelephonyManager.NETWORK_TYPE_LTE:
                                case TelephonyManager.NETWORK_TYPE_HSPAP:
                                case TelephonyManager.NETWORK_TYPE_HSPA:
                                case TelephonyManager.NETWORK_TYPE_HSDPA:
                                case TelephonyManager.NETWORK_TYPE_HSUPA:
                                    return 2; // 4G/3G
                                default:
                                    return 3; // 2G
                            }
                        }
                    default:
                        return 0; // 其他网络
                }
            }
        }
        return 0; // 无网络
    }
    
    /**
     * 检查服务器是否可达
     */
    public static boolean isServerReachable(String serverUrl) {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(AppConfig.CONNECTION_TIMEOUT, TimeUnit.MILLISECONDS)
                .readTimeout(AppConfig.READ_TIMEOUT, TimeUnit.MILLISECONDS)
                .build();
        
        Request request = new Request.Builder()
                .url(serverUrl + "/health")
                .get()
                .build();
        
        try {
            Response response = client.newCall(request).execute();
            return response.isSuccessful();
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * 创建 OkHttpClient 实例
     */
    public static OkHttpClient createOkHttpClient() {
        return new OkHttpClient.Builder()
                .connectTimeout(AppConfig.CONNECTION_TIMEOUT, TimeUnit.MILLISECONDS)
                .readTimeout(AppConfig.READ_TIMEOUT, TimeUnit.MILLISECONDS)
                .writeTimeout(AppConfig.WRITE_TIMEOUT, TimeUnit.MILLISECONDS)
                .build();
    }
    
    /**
     * 根据网络类型获取批处理大小
     */
    public static int getBatchSize(int networkType) {
        switch (networkType) {
            case 1: // WiFi
                return 20; // WiFi 环境下批处理大小更大
            case 2: // 4G/3G
                return 10; // 移动网络下批处理大小适中
            case 3: // 2G
                return 5; // 2G 网络下批处理大小较小
            default:
                return 10; // 默认值
        }
    }
    
    /**
     * 根据网络类型获取上传间隔
     */
    public static long getUploadInterval(int networkType) {
        switch (networkType) {
            case 1: // WiFi
                return 30 * 1000; // WiFi 环境下上传间隔更短
            case 2: // 4G/3G
                return 60 * 1000; // 移动网络下上传间隔适中
            case 3: // 2G
                return 120 * 1000; // 2G 网络下上传间隔更长
            default:
                return 60 * 1000; // 默认值
        }
    }
}
