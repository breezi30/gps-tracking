# MongoDB 功能验证指南

本文档详细介绍如何验证 MongoDB 是否正常接收和存储手机上报的位置数据。

## 方法 1：使用 MongoDB Shell 直接查询

### 步骤 1：连接到 MongoDB

1. 打开终端或命令提示符
2. 运行以下命令连接到 MongoDB：
   ```bash
   mongo
   ```
   或指定连接字符串（如果 MongoDB 不在本地）：
   ```bash
   mongo mongodb://localhost:27017/gps-tracking
   ```

### 步骤 2：查看数据库和集合

1. 切换到 GPS 跟踪数据库：
   ```javascript
   use gps-tracking
   ```
2. 查看所有集合：
   ```javascript
   show collections
   ```
   你应该能看到 `devices` 和 `locations` 集合。

### 步骤 3：查询位置数据

1. 查询所有位置数据（按时间戳降序排序）：
   ```javascript
   db.locations.find().sort({ timestamp: -1 }).limit(10)
   ```
2. 按设备ID查询位置数据：
   ```javascript
   db.locations.find({ deviceId: "你的设备ID" }).sort({ timestamp: -1 }).limit(10)
   ```
3. 查看设备列表：
   ```javascript
   db.devices.find()
   ```

## 方法 2：使用 MongoDB 可视化工具

### 推荐工具

- **MongoDB Compass**（官方可视化工具）
- **Robo 3T**（开源可视化工具）
- **Studio 3T**（功能丰富的商业工具）

### 使用步骤

1. 下载并安装 MongoDB Compass
2. 连接到 MongoDB 服务器（默认地址：`mongodb://localhost:27017`）
3. 选择 `gps-tracking` 数据库
4. 查看 `locations` 集合中的数据
5. 使用筛选功能按设备ID或时间范围查询

## 方法 3：检查服务器日志

1. 查看服务器运行日志：
   ```bash
   # 如果使用 pm2 运行
   pm2 logs gps-tracking-server

   # 或查看特定日志文件
   cat /root/.pm2/logs/gps-tracking-server-out.log
   ```
2. 检查是否有位置数据上传的成功日志，例如：
   ```
   位置数据上传成功
   批量位置数据上传成功，上传数量: 5
   ```

## 方法 4：使用 API 接口查询

1. 使用 curl 或 Postman 调用历史轨迹查询接口：
   ```bash
   # 查询指定设备的历史轨迹
   curl "http://服务器IP:3000/api/locations/history/设备ID"

   # 查询所有设备
   curl "http://服务器IP:3000/api/locations/devices"
   ```

## 方法 5：添加调试日志

在服务器代码中添加更详细的调试日志，以便追踪数据流程：

1. 修改 `server.js` 文件，在位置数据上传接口中添加更多日志：
   ```javascript
   // 位置数据上传
   app.post('/api/locations/upload', validateLocationData, async (req, res) => {
     try {
       const { deviceId, latitude, longitude, timestamp } = req.body;
       console.log('收到位置数据:', { deviceId, latitude, longitude, timestamp });
       // 原有代码...
     } catch (error) {
       console.error('位置数据上传失败:', error);
       return res.status(500).json({ message: '服务器内部错误' });
     }
   });
   ```
2. 重启服务器后，查看日志确认数据是否正确接收。

## 调试技巧

1. **检查网络连接**：确保手机和服务器之间网络连接正常
2. **验证设备ID**：确认手机上报的设备ID与服务器中存储的一致
3. **检查时间戳**：验证位置数据的时间戳是否合理
4. **查看批量上传**：如果使用批量上传，检查批次大小和频率
5. **测试单个上传**：使用 curl 或 Postman 测试单个位置数据上传

## 常见问题排查

### 1. 数据未保存到 MongoDB

- 检查 MongoDB 服务是否运行
- 检查 MongoDB 连接字符串是否正确
- 检查服务器日志是否有连接错误

### 2. 数据查询为空

- 检查设备ID是否正确
- 检查时间范围是否合理
- 检查数据是否确实已上传

### 3. 批量上传失败

- 检查批量上传的数据格式
- 检查网络连接稳定性
- 检查服务器内存和处理能力

通过以上方法和技巧，你应该能够有效验证 MongoDB 是否正常接收和存储手机上报的位置数据，并进行故障排查。

<br />

## 其他清空数据的方法

### 1. MongoDB Shell

```
mongosh
use gps-tracking
db.locations.deleteMany({})  # 清空 locations 集合
db.devices.deleteMany({})    # 清空 devices 集合
```

