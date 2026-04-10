const dotenv = require('dotenv');

// 加载环境变量
if (process.env.NODE_ENV !== 'production') {
  dotenv.config();
}

const config = {
  // 服务器配置
  PORT: process.env.PORT || 3000,
  
  // MongoDB配置
  MONGODB_URI: process.env.MONGODB_URI || 'mongodb://localhost:27017/gps-tracking',
  
  // 加密配置
  ENCRYPTION_KEY: process.env.ENCRYPTION_KEY || 'your-secret-key',
  
  // 日志配置
  LOG_LEVEL: process.env.LOG_LEVEL || 'info'
};

module.exports = config;