/**
 * 位置服务
 */

const Device = require('../model/Device');
const Location = require('../model/Location');
const config = require('../config');

class LocationService {
  /**
   * 上传单条位置数据
   */
  async uploadLocation(data) {
    try {
      const { deviceId, latitude, longitude, timestamp, accuracy, speed, altitude } = data;
      
      // 验证设备是否存在，不存在则创建
      let device = await Device.findOne({ deviceId });
      if (!device) {
        device = new Device({
          deviceId,
          deviceName: `Device ${deviceId}`,
          status: 'active'
        });
        await device.save();
      } else {
        // 更新设备最后 seen 时间
        device.lastSeen = new Date();
        await device.save();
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
      return location;
    } catch (error) {
      console.error('上传位置数据失败:', error);
      throw error;
    }
  }
  
  /**
   * 批量上传位置数据
   */
  async uploadBatchLocations(locations) {
    try {
      const savedLocations = [];
      
      for (const locationData of locations) {
        try {
          const location = await this.uploadLocation(locationData);
          savedLocations.push(location);
        } catch (error) {
          console.error('批量上传单个位置失败:', error);
          // 继续处理其他位置数据
        }
      }
      
      return savedLocations;
    } catch (error) {
      console.error('批量上传位置数据失败:', error);
      throw error;
    }
  }
  
  /**
   * 获取设备当前位置
   */
  async getCurrentLocation(deviceId) {
    try {
      const location = await Location.findOne({ deviceId })
        .sort({ timestamp: -1 })
        .exec();
      
      return location;
    } catch (error) {
      console.error('获取当前位置失败:', error);
      throw error;
    }
  }
  
  /**
   * 获取设备历史轨迹
   */
  async getHistoryLocations(deviceId, start, end, limit = 100) {
    try {
      const query = { deviceId };
      
      if (start) {
        query.timestamp = { ...query.timestamp, $gte: new Date(start) };
      }
      
      if (end) {
        query.timestamp = { ...query.timestamp, $lte: new Date(end) };
      }
      
      const locations = await Location.find(query)
        .sort({ timestamp: 1 })
        .limit(limit)
        .exec();
      
      return locations;
    } catch (error) {
      console.error('获取历史轨迹失败:', error);
      throw error;
    }
  }
  
  /**
   * 获取设备列表
   */
  async getDevices() {
    try {
      const devices = await Device.find({ status: 'active' }).exec();
      return devices;
    } catch (error) {
      console.error('获取设备列表失败:', error);
      throw error;
    }
  }
}

module.exports = new LocationService();
