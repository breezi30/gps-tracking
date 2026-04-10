const Device = require('../model/Device');
const Location = require('../model/Location');
const { validateLocationData, validateBatchLocationData } = require('../util/validator');

/**
 * 上传单条位置数据
 * @param {Object} locationData - 位置数据
 * @returns {Promise<Object>} 操作结果
 */
const uploadLocation = async (locationData) => {
  // 验证位置数据
  const validation = validateLocationData(locationData);
  if (!validation.isValid) {
    throw new Error(validation.errors.join(', '));
  }

  try {
    // 查找或创建设备
    let device = await Device.findOne({ deviceId: locationData.deviceId });
    if (!device) {
      device = new Device({
        deviceId: locationData.deviceId,
        name: `Device ${locationData.deviceId}`,
        status: 'online'
      });
    } else {
      device.status = 'online';
      device.lastOnline = new Date();
    }

    // 创建位置记录
    const location = new Location({
      deviceId: locationData.deviceId,
      latitude: locationData.latitude,
      longitude: locationData.longitude,
      altitude: locationData.altitude || 0,
      speed: locationData.speed || 0,
      accuracy: locationData.accuracy || 0,
      timestamp: locationData.timestamp || new Date()
    });

    // 保存位置记录
    await location.save();

    // 更新设备的最后位置
    device.lastLocation = location._id;
    await device.save();

    return {
      success: true,
      message: '位置数据上传成功',
      data: {
        locationId: location._id,
        deviceId: location.deviceId
      }
    };
  } catch (error) {
    console.error('上传位置数据失败:', error);
    throw new Error('上传位置数据失败');
  }
};

/**
 * 批量上传位置数据
 * @param {Array} locations - 位置数据数组
 * @returns {Promise<Object>} 操作结果
 */
const uploadBatchLocations = async (locations) => {
  // 验证批量位置数据
  const validation = validateBatchLocationData(locations);
  if (!validation.isValid) {
    throw new Error(validation.errors.join(', '));
  }

  try {
    const results = [];
    const deviceMap = new Map();
    
    // 批量处理位置数据
    const locationPromises = locations.map(async (locationData) => {
      // 创建位置记录
      const location = new Location({
        deviceId: locationData.deviceId,
        latitude: locationData.latitude,
        longitude: locationData.longitude,
        altitude: locationData.altitude || 0,
        speed: locationData.speed || 0,
        accuracy: locationData.accuracy || 0,
        timestamp: locationData.timestamp || new Date()
      });

      // 保存位置记录
      await location.save();
      return location;
    });

    // 并行保存位置数据
    const savedLocations = await Promise.all(locationPromises);

    // 处理设备更新
    for (const location of savedLocations) {
      let device = deviceMap.get(location.deviceId);
      if (!device) {
        // 查找或创建设备
        device = await Device.findOne({ deviceId: location.deviceId });
        if (!device) {
          device = new Device({
            deviceId: location.deviceId,
            name: `Device ${location.deviceId}`,
            status: 'online'
          });
        } else {
          device.status = 'online';
          device.lastOnline = new Date();
        }
        deviceMap.set(location.deviceId, device);
      }

      // 更新设备的最后位置
      device.lastLocation = location._id;

      results.push({
        locationId: location._id,
        deviceId: location.deviceId
      });
    }

    // 批量更新设备
    const deviceUpdatePromises = Array.from(deviceMap.values()).map(device => device.save());
    await Promise.all(deviceUpdatePromises);

    return {
      success: true,
      message: `成功上传 ${results.length} 条位置数据`,
      data: results
    };
  } catch (error) {
    console.error('批量上传位置数据失败:', error);
    throw new Error('批量上传位置数据失败');
  }
};

/**
 * 获取设备当前位置
 * @param {string} deviceId - 设备ID
 * @returns {Promise<Object>} 操作结果
 */
const getCurrentLocation = async (deviceId) => {
  try {
    const device = await Device.findOne({ deviceId }).populate('lastLocation');
    if (!device) {
      throw new Error('设备不存在');
    }

    if (!device.lastLocation) {
      throw new Error('设备暂无位置数据');
    }

    return {
      success: true,
      message: '获取当前位置成功',
      data: device.lastLocation
    };
  } catch (error) {
    console.error('获取当前位置失败:', error);
    throw error;
  }
};

/**
 * 获取设备历史轨迹
 * @param {string} deviceId - 设备ID
 * @param {Object} options - 查询选项
 * @returns {Promise<Object>} 操作结果
 */
const getHistoryLocations = async (deviceId, options = {}) => {
  try {
    const { startDate, endDate, limit = 100 } = options;

    const query = { deviceId };

    // 添加时间范围查询
    if (startDate) {
      query.timestamp = { ...query.timestamp, $gte: new Date(startDate) };
    }

    if (endDate) {
      query.timestamp = { ...query.timestamp, $lte: new Date(endDate) };
    }

    // 查询历史轨迹
    const locations = await Location.find(query)
      .sort({ timestamp: -1 })
      .limit(parseInt(limit));

    return {
      success: true,
      message: '获取历史轨迹成功',
      data: locations
    };
  } catch (error) {
    console.error('获取历史轨迹失败:', error);
    throw new Error('获取历史轨迹失败');
  }
};

/**
 * 获取设备列表
 * @returns {Promise<Object>} 操作结果
 */
const getDevices = async () => {
  try {
    const devices = await Device.find().populate('lastLocation');

    return {
      success: true,
      message: '获取设备列表成功',
      data: devices
    };
  } catch (error) {
    console.error('获取设备列表失败:', error);
    throw new Error('获取设备列表失败');
  }
};

module.exports = {
  uploadLocation,
  uploadBatchLocations,
  getCurrentLocation,
  getHistoryLocations,
  getDevices
};