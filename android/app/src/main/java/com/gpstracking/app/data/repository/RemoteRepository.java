package com.gpstracking.app.data.repository;

import com.google.gson.Gson;
import com.gpstracking.app.data.model.LocationData;
import com.gpstracking.app.data.util.NetworkUtil;

import java.io.IOException;
import java.util.List;

/**
 * 远程数据仓库
 */
public class RemoteRepository {
    private static final String UPLOAD_ENDPOINT = "/api/locations/upload";
    private static final String BATCH_UPLOAD_ENDPOINT = "/api/locations/upload/batch";
    private static final String CURRENT_LOCATION_ENDPOINT = "/api/locations/current";
    private static final String HISTORY_LOCATIONS_ENDPOINT = "/api/locations/history";
    private static final String DEVICES_ENDPOINT = "/api/locations/devices";

    private String serverUrl;
    private Gson gson;

    public RemoteRepository(String serverUrl) {
        this.serverUrl = serverUrl;
        this.gson = new Gson();
    }

    /**
     * 上传单条位置数据
     * @param locationData 位置数据
     * @return 响应结果
     * @throws IOException 网络异常
     */
    public String uploadLocation(LocationData locationData) throws IOException {
        String url = serverUrl + UPLOAD_ENDPOINT;
        String json = gson.toJson(locationData);
        return NetworkUtil.post(url, json);
    }

    /**
     * 批量上传位置数据
     * @param locations 位置数据列表
     * @return 响应结果
     * @throws IOException 网络异常
     */
    public String uploadBatchLocations(List<LocationData> locations) throws IOException {
        String url = serverUrl + BATCH_UPLOAD_ENDPOINT;
        BatchRequest batchRequest = new BatchRequest(locations);
        String json = gson.toJson(batchRequest);
        return NetworkUtil.post(url, json);
    }

    /**
     * 获取设备当前位置
     * @param deviceId 设备ID
     * @return 响应结果
     * @throws IOException 网络异常
     */
    public String getCurrentLocation(String deviceId) throws IOException {
        String url = serverUrl + CURRENT_LOCATION_ENDPOINT + "/" + deviceId;
        return NetworkUtil.get(url);
    }

    /**
     * 获取设备历史轨迹
     * @param deviceId 设备ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param limit 限制数量
     * @return 响应结果
     * @throws IOException 网络异常
     */
    public String getHistoryLocations(String deviceId, String startDate, String endDate, int limit) throws IOException {
        String url = serverUrl + HISTORY_LOCATIONS_ENDPOINT + "/" + deviceId;
        if (startDate != null || endDate != null || limit > 0) {
            url += "?";
            if (startDate != null) {
                url += "startDate=" + startDate;
            }
            if (endDate != null) {
                url += startDate != null ? "&" : "";  
                url += "endDate=" + endDate;
            }
            if (limit > 0) {
                url += (startDate != null || endDate != null) ? "&" : "";
                url += "limit=" + limit;
            }
        }
        return NetworkUtil.get(url);
    }

    /**
     * 获取设备列表
     * @return 响应结果
     * @throws IOException 网络异常
     */
    public String getDevices() throws IOException {
        String url = serverUrl + DEVICES_ENDPOINT;
        return NetworkUtil.get(url);
    }

    /**
     * 批量上传请求类
     */
    private static class BatchRequest {
        private List<LocationData> locations;

        public BatchRequest(List<LocationData> locations) {
            this.locations = locations;
        }

        public List<LocationData> getLocations() {
            return locations;
        }

        public void setLocations(List<LocationData> locations) {
            this.locations = locations;
        }
    }
}