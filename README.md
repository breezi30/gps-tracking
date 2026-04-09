# GPS 位置追踪系统 v2.0

一个功能完善的 GPS 位置追踪系统，包含服务器端和 Android 客户端。

## 功能特性

### 服务器端
- **位置数据上传**：支持单条和批量上传
- **设备管理**：自动创建设备记录，跟踪设备状态
- **历史轨迹查询**：按设备ID和时间范围查询
- **数据验证**：验证位置数据的有效性
- **加密支持**：支持数据加密传输
- **限流保护**：防止请求过于频繁
- **健康检查**：监控服务状态

### Android 端
- **位置采集**：使用 FusedLocationProviderClient 高效采集位置
- **数据处理**：过滤无效位置，优化位置更新策略
- **本地存储**：缓存位置数据，支持离线操作
- **批量上传**：根据网络状态调整上传策略
- **立即上传**：手动触发上传功能
- **后台服务**：前台服务确保后台运行
- **服务器配置**：可配置服务器地址
- **设备ID管理**：自动生成和存储设备ID

## 技术栈

### 服务器端
- **框架**：Express.js
- **数据库**：MongoDB
- **依赖**：express, cors, mongoose, dotenv, express-rate-limit

### Android 端
- **语言**：Java
- **网络**：OkHttp
- **位置**：Google Play Services Location
- **存储**：SharedPreferences
- **加密**：AES-256

## 目录结构

### 服务器端
```
server/
├── src/
│   ├── api/              # API 接口
│   │   └── location.js   # 位置相关接口
│   ├── model/            # 数据模型
│   │   ├── Device.js     # 设备模型
│   │   └── Location.js   # 位置模型
│   ├── service/          # 业务逻辑
│   │   └── locationService.js  # 位置服务
│   ├── util/             # 工具类
│   │   ├── encryption.js # 加密工具
│   │   └── validator.js  # 验证工具
│   └── config/           # 配置
│       └── index.js      # 配置文件
├── package.json          # 项目配置
└── server.js             # 主服务器文件
```

### Android 端
```
android/app/src/main/java/com/gpstracking/app/
├── ui/                # 界面相关
│   ├── MainActivity.java
│   └── SettingsActivity.java
├── service/            # 服务相关
│   └── LocationService.java
├── data/               # 数据相关
│   ├── model/          # 数据模型
│   │   ├── LocationData.java
│   │   └── DeviceInfo.java
│   ├── repository/      # 数据仓库
│   │   ├── LocalRepository.java
│   │   └── RemoteRepository.java
│   └── util/           # 工具类
│       ├── EncryptionUtil.java
│       └── NetworkUtil.java
└── config/             # 配置
    └── AppConfig.java
```

## 快速开始

### 服务器端
1. **安装依赖**
   ```bash
   cd server
   npm install
   ```

2. **启动服务器**
   ```bash
   npm start
   ```
   服务器默认运行在 `http://0.0.0.0:3000`

3. **环境变量**
   可以创建 `.env` 文件配置环境变量：
   ```
   PORT=3000
   MONGODB_URI=mongodb://localhost:27017/gps-tracking
   ENCRYPTION_KEY=GPS1234567890ABC
   ```

### Android 端
1. **配置服务器地址**
   - 在 `SettingsActivity` 中配置服务器地址
   - 默认为 `http://144.202.124.80:3000`

2. **启动服务**
   - 打开应用，点击「开始追踪」按钮
   - 服务会在后台运行，持续采集和上传位置数据

3. **立即上传**
   - 点击「立即上传」按钮，手动触发位置数据上传

## API 接口

### 位置上传
- **单条上传**：`POST /api/locations/upload`
  ```json
  {
    "deviceId": "device-001",
    "latitude": 39.9042,
    "longitude": 116.4074,
    "timestamp": 1620000000000,
    "accuracy": 10,
    "speed": 5,
    "altitude": 100
  }
  ```

- **批量上传**：`POST /api/locations/upload/batch`
  ```json
  {
    "locations": [
      {
        "deviceId": "device-001",
        "latitude": 39.9042,
        "longitude": 116.4074,
        "timestamp": 1620000000000,
        "accuracy": 10,
        "speed": 5,
        "altitude": 100
      }
    ]
  }
  ```

### 位置查询
- **当前位置**：`GET /api/locations/current/:deviceId`
- **历史轨迹**：`GET /api/locations/history/:deviceId?start=2023-01-01&end=2023-01-31&limit=100`

### 设备管理
- **设备列表**：`GET /api/locations/devices`

### 健康检查
- **健康状态**：`GET /health`

## 配置说明

### 服务器端配置
- `PORT`：服务器端口（默认 3000）
- `MONGODB_URI`：MongoDB 连接字符串
- `ENCRYPTION_KEY`：加密密钥
- `LOG_LEVEL`：日志级别

### Android 端配置
- `DEFAULT_SERVER_URL`：默认服务器地址
- `DEFAULT_LOCATION_INTERVAL`：默认位置更新间隔
- `DEFAULT_LOCATION_DISTANCE`：默认位置更新距离
- `BATCH_UPLOAD_SIZE`：批量上传大小
- `MAX_QUEUE_SIZE`：最大队列大小
- `RETRY_COUNT`：重试次数
- `RETRY_DELAY`：重试延迟

## 故障排查

### 服务器端
- **MongoDB 连接失败**：检查 MongoDB 服务是否运行
- **端口被占用**：修改 `PORT` 环境变量
- **权限问题**：检查文件权限

### Android 端
- **位置权限**：确保应用有位置权限
- **网络连接**：检查网络状态
- **服务器地址**：确保服务器地址正确
- **后台限制**：检查系统后台限制设置

## 性能优化

### 服务器端
- **索引优化**：为常用查询创建索引
- **批量处理**：使用批量操作减少数据库操作次数
- **缓存机制**：缓存热点数据

### Android 端
- **位置策略**：根据移动速度和网络状态调整位置更新频率
- **批量上传**：减少网络请求次数
- **电量优化**：在低电量时降低更新频率
- **网络优化**：根据网络类型调整上传策略

## 安全措施

- **数据加密**：敏感数据加密传输
- **输入验证**：验证所有输入数据
- **限流保护**：防止恶意请求
- **错误处理**：避免泄露敏感信息

## 版本历史

- **v2.0**：重构架构，优化上传逻辑
- **v1.0**：初始版本

## 许可证

MIT
