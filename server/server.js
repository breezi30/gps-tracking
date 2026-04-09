/**
 * 主服务器文件
 */

const express = require('express');
const cors = require('cors');
const mongoose = require('mongoose');
const rateLimit = require('express-rate-limit');
const config = require('./src/config');
const locationApi = require('./src/api/location');

const app = express();

// 中间件
app.use(cors());
app.use(express.json());
app.use(express.urlencoded({ extended: true }));

// 限流
const limiter = rateLimit({
  windowMs: config.rateLimit.windowMs,
  max: config.rateLimit.max,
  message: {
    message: '请求过于频繁，请稍后再试'
  }
});
app.use(limiter);

// 静态文件服务
app.use(express.static('public'));

// API 路由
app.use('/api/locations', locationApi);

// 健康检查
app.get('/health', (req, res) => {
  res.status(200).json({
    message: '服务运行正常'
  });
});

// 404 处理
app.use((req, res) => {
  res.status(404).json({
    message: '接口不存在'
  });
});

// 错误处理
app.use((err, req, res, next) => {
  console.error('服务器错误:', err);
  res.status(500).json({
    message: '服务器内部错误'
  });
});

// 连接 MongoDB
mongoose.connect(config.mongodb.uri)
  .then(() => {
    console.log('MongoDB 连接成功');
    // 启动服务器
    app.listen(config.server.port, config.server.host, () => {
      console.log(`服务器运行在 http://${config.server.host}:${config.server.port}`);
    });
  })
  .catch(err => {
    console.error('MongoDB 连接失败:', err);
    process.exit(1);
  });
