const express = require('express');
const cors = require('cors');
const dotenv = require('dotenv');
const bodyParser = require('body-parser');
const mongoose = require('mongoose');

// 加载环境变量
dotenv.config();

const app = express();
const PORT = process.env.PORT || 3000;
const MONGODB_URI = process.env.MONGODB_URI || 'mongodb://localhost:27017/gps-tracking';

// 导入模型
const Device = require('./models/device');
const Location = require('./models/location');

// 中间件
app.use(cors());
app.use(bodyParser.json());
app.use(bodyParser.urlencoded({ extended: true }));

// 静态文件服务
app.use(express.static('public'));

// 连接数据库
mongoose.connect(MONGODB_URI)
  .then(() => console.log('MongoDB 连接成功'))
  .catch(err => console.error('MongoDB 连接失败:', err));

// 位置数据验证中间件
const validateLocationData = (req, res, next) => {
  const { deviceId, latitude, longitude, timestamp } = req.body;
  
  if (!deviceId || typeof deviceId !== 'string') {
    return res.status(400).json({ message: '设备ID不能为空且必须为字符串' });
  }
  
  if (typeof latitude !== 'number' || latitude < -90 || latitude > 90) {
    return res.status(400).json({ message: '纬度必须为-90到90之间的数字' });
  }
  
  if (typeof longitude !== 'number' || longitude < -180 || longitude > 180) {
    return res.status(400).json({ message: '经度必须为-180到180之间的数字' });
  }
  
  if (!timestamp || isNaN(new Date(timestamp).getTime())) {
    return res.status(400).json({ message: '时间戳不能为空且必须为有效日期' });
  }
  
  next();
};

// 位置数据上传
app.post('/api/locations/upload', validateLocationData, async (req, res) => {
  try {
    console.log('使用 MongoDB 模式上传位置数据');
    const { deviceId, latitude, longitude, timestamp, accuracy, speed, altitude } = req.body;
    
    // 验证设备是否存在，不存在则创建
    let device = await Device.findOne({ deviceId });
    if (!device) {
      device = new Device({
        deviceId,
        deviceName: `Device ${deviceId}`,
        status: 'active'
      });
      await device.save();
      console.log('创建新设备:', deviceId);
    }
    
    // 创建位置记录
    const location = new Location({
      deviceId,
      latitude,
      longitude,
      timestamp: new Date(timestamp),
      accuracy: accuracy || 0,
      speed: speed || 0,
      altitude: altitude || 0
    });
    
    await location.save();
    console.log('保存位置数据:', deviceId, latitude, longitude);
    return res.status(201).json({ message: '位置数据上传成功', data: location });
  } catch (error) {
    console.error('位置数据上传失败:', error);
    return res.status(500).json({ message: '服务器内部错误' });
  }
});

// 当前位置查询
app.get('/api/locations/current/:deviceId', async (req, res) => {
  try {
    const { deviceId } = req.params;
    
    if (!deviceId || typeof deviceId !== 'string') {
      return res.status(400).json({ message: '设备ID不能为空且必须为字符串' });
    }
    
    // 查找设备最新位置
    const location = await Location.findOne({ deviceId })
      .sort({ timestamp: -1 })
      .exec();
    
    if (!location) {
      return res.status(404).json({ message: '未找到设备位置数据' });
    }
    
    return res.status(200).json({ message: '获取当前位置成功', data: location });
  } catch (error) {
    console.error('获取当前位置失败:', error);
    return res.status(500).json({ message: '服务器内部错误' });
  }
});

// 历史轨迹查询
app.get('/api/locations/history/:deviceId', async (req, res) => {
  try {
    const { deviceId } = req.params;
    const { start, end, limit = 1000 } = req.query;
    
    if (!deviceId || typeof deviceId !== 'string') {
      return res.status(400).json({ message: '设备ID不能为空且必须为字符串' });
    }
    
    // 验证limit参数
    const limitNum = parseInt(limit);
    if (isNaN(limitNum) || limitNum <= 0 || limitNum > 5000) {
      return res.status(400).json({ message: 'limit参数必须为1-5000之间的数字' });
    }
    
    // 构建查询条件
    const query = { deviceId };
    
    // 添加时间范围过滤
    if (start) {
      const startDate = new Date(start);
      if (isNaN(startDate.getTime())) {
        return res.status(400).json({ message: '开始时间格式无效' });
      }
      query.timestamp = { ...query.timestamp, $gte: startDate };
    }
    if (end) {
      const endDate = new Date(end);
      if (isNaN(endDate.getTime())) {
        return res.status(400).json({ message: '结束时间格式无效' });
      }
      query.timestamp = { ...query.timestamp, $lte: endDate };
    }
    
    // 按时间戳升序排序，并限制返回数量
    const locations = await Location.find(query)
      .sort({ timestamp: 1 })
      .limit(limitNum)
      .exec();
    
    return res.status(200).json({ message: '获取历史轨迹成功', data: locations });
  } catch (error) {
    console.error('获取历史轨迹失败:', error);
    return res.status(500).json({ message: '服务器内部错误' });
  }
});

// 设备列表查询
app.get('/api/locations/devices', async (req, res) => {
  try {
    const devices = await Device.find().exec();
    return res.status(200).json({ message: '获取设备列表成功', data: devices });
  } catch (error) {
    console.error('获取设备列表失败:', error);
    return res.status(500).json({ message: '服务器内部错误' });
  }
});

// 健康检查
app.get('/health', (req, res) => {
  res.status(200).json({ message: '服务运行正常' });
});

// 测试接口
app.get('/', (req, res) => {
  console.log('测试接口被调用');
  res.status(200).json({ message: '测试接口响应，使用 index.js 文件' });
});

// 全局错误处理中间件
app.use((err, req, res, next) => {
  // 处理请求中止错误
  if (err.name === 'BadRequestError' && err.message === 'request aborted') {
    console.warn('请求被中止:', err);
    return res.status(400).json({ message: '请求被中止，请重试' });
  }
  
  // 处理其他错误
  console.error('服务器错误:', err);
  return res.status(500).json({ message: '服务器内部错误' });
});

// 启动服务器
app.listen(PORT, () => {
  console.log(`服务器启动，使用 index.js 文件`);
  console.log(`服务器运行在 http://localhost:${PORT}`);
});

