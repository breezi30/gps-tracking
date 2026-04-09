/**
 * 位置 API 接口
 */

const express = require('express');
const router = express.Router();
const locationService = require('../service/locationService');
const validator = require('../util/validator');
const encryption = require('../util/encryption');

/**
 * 上传单条位置数据
 */
router.post('/upload', async (req, res) => {
  try {
    console.log('上传单条位置数据');
    
    let locationData;
    
    // 检查是否为加密数据
    if (req.body.encrypted) {
      // 解密数据
      locationData = encryption.decrypt(req.body);
    } else {
      // 非加密数据
      locationData = req.body;
    }
    
    // 验证数据
    validator.validateLocationData(locationData);
    
    // 上传位置数据
    const location = await locationService.uploadLocation(locationData);
    
    res.status(201).json({
      message: '位置数据上传成功',
      data: location
    });
  } catch (error) {
    console.error('上传位置数据失败:', error);
    res.status(400).json({
      message: error.message
    });
  }
});

/**
 * 批量上传位置数据
 */
router.post('/upload/batch', async (req, res) => {
  try {
    console.log('批量上传位置数据');
    
    let locations;
    
    // 检查是否为加密数据
    if (req.body.encrypted) {
      // 解密数据
      const decryptedData = encryption.decrypt(req.body);
      locations = decryptedData.locations;
    } else {
      // 非加密数据
      locations = req.body.locations;
    }
    
    // 验证数据
    validator.validateBatchLocations(locations);
    
    // 批量上传位置数据
    const savedLocations = await locationService.uploadBatchLocations(locations);
    
    res.status(201).json({
      message: '批量位置数据上传成功',
      data: savedLocations,
      count: savedLocations.length
    });
  } catch (error) {
    console.error('批量上传位置数据失败:', error);
    res.status(400).json({
      message: error.message
    });
  }
});

/**
 * 获取设备当前位置
 */
router.get('/current/:deviceId', async (req, res) => {
  try {
    console.log('获取设备当前位置');
    
    const { deviceId } = req.params;
    
    // 验证设备ID
    validator.validateDeviceId(deviceId);
    
    // 获取当前位置
    const location = await locationService.getCurrentLocation(deviceId);
    
    if (!location) {
      return res.status(404).json({
        message: '未找到设备位置数据'
      });
    }
    
    res.status(200).json({
      message: '获取当前位置成功',
      data: location
    });
  } catch (error) {
    console.error('获取当前位置失败:', error);
    res.status(400).json({
      message: error.message
    });
  }
});

/**
 * 获取设备历史轨迹
 */
router.get('/history/:deviceId', async (req, res) => {
  try {
    console.log('获取设备历史轨迹');
    
    const { deviceId } = req.params;
    const { start, end, limit } = req.query;
    
    // 验证设备ID
    validator.validateDeviceId(deviceId);
    
    // 验证时间范围
    validator.validateTimeRange(start, end);
    
    // 获取历史轨迹
    const locations = await locationService.getHistoryLocations(
      deviceId,
      start,
      end,
      parseInt(limit) || 100
    );
    
    res.status(200).json({
      message: '获取历史轨迹成功',
      data: locations,
      count: locations.length
    });
  } catch (error) {
    console.error('获取历史轨迹失败:', error);
    res.status(400).json({
      message: error.message
    });
  }
});

/**
 * 获取设备列表
 */
router.get('/devices', async (req, res) => {
  try {
    console.log('获取设备列表');
    
    // 获取设备列表
    const devices = await locationService.getDevices();
    
    res.status(200).json({
      message: '获取设备列表成功',
      data: devices,
      count: devices.length
    });
  } catch (error) {
    console.error('获取设备列表失败:', error);
    res.status(500).json({
      message: '服务器内部错误'
    });
  }
});

module.exports = router;
