const express = require('express');
const router = express.Router();
const locationService = require('../service/locationService');

/**
 * 单条上传接口
 * POST /api/locations/upload
 */
router.post('/upload', async (req, res) => {
  try {
    const locationData = req.body;
    const result = await locationService.uploadLocation(locationData);
    res.status(200).json(result);
  } catch (error) {
    res.status(400).json({
      success: false,
      message: error.message
    });
  }
});

/**
 * 批量上传接口
 * POST /api/locations/upload/batch
 */
router.post('/upload/batch', async (req, res) => {
  try {
    const locations = req.body.locations;
    const result = await locationService.uploadBatchLocations(locations);
    res.status(200).json(result);
  } catch (error) {
    res.status(400).json({
      success: false,
      message: error.message
    });
  }
});

/**
 * 当前位置接口
 * GET /api/locations/current/:deviceId
 */
router.get('/current/:deviceId', async (req, res) => {
  try {
    const { deviceId } = req.params;
    const result = await locationService.getCurrentLocation(deviceId);
    res.status(200).json(result);
  } catch (error) {
    res.status(404).json({
      success: false,
      message: error.message
    });
  }
});

/**
 * 历史轨迹接口
 * GET /api/locations/history/:deviceId
 */
router.get('/history/:deviceId', async (req, res) => {
  try {
    const { deviceId } = req.params;
    const { startDate, endDate, limit } = req.query;
    
    const options = {
      startDate,
      endDate,
      limit
    };
    
    const result = await locationService.getHistoryLocations(deviceId, options);
    res.status(200).json(result);
  } catch (error) {
    res.status(400).json({
      success: false,
      message: error.message
    });
  }
});

/**
 * 设备列表接口
 * GET /api/locations/devices
 */
router.get('/devices', async (req, res) => {
  try {
    const result = await locationService.getDevices();
    res.status(200).json(result);
  } catch (error) {
    res.status(500).json({
      success: false,
      message: error.message
    });
  }
});

module.exports = router;