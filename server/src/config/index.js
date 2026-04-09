/**
 * 服务器配置文件
 */

require('dotenv').config();

module.exports = {
  // 服务器配置
  server: {
    port: process.env.PORT || 3000,
    host: process.env.HOST || '0.0.0.0'
  },
  
  // MongoDB 配置
  mongodb: {
    uri: process.env.MONGODB_URI || 'mongodb://localhost:27017/gps-tracking'
  },
  
  // 加密配置
  encryption: {
    key: process.env.ENCRYPTION_KEY || 'GPS1234567890ABC',
    algorithm: 'aes-256-cbc'
  },
  
  // 上传配置
  upload: {
    batchSize: 10,
    maxQueueSize: 100,
    retryCount: 3,
    retryDelay: 5000
  },
  
  // 日志配置
  logger: {
    level: process.env.LOG_LEVEL || 'info'
  },
  
  // 限流配置
  rateLimit: {
    windowMs: 15 * 60 * 1000, // 15分钟
    max: 100 // 每IP限制100个请求
  }
};
