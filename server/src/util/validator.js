/**
 * 验证工具
 */

class Validator {
  /**
   * 验证位置数据
   */
  validateLocationData(data) {
    if (!data) {
      throw new Error('位置数据不能为空');
    }
    
    if (!data.deviceId || typeof data.deviceId !== 'string') {
      throw new Error('设备ID不能为空且必须为字符串');
    }
    
    if (typeof data.latitude !== 'number' || data.latitude < -90 || data.latitude > 90) {
      throw new Error('纬度必须为-90到90之间的数字');
    }
    
    if (typeof data.longitude !== 'number' || data.longitude < -180 || data.longitude > 180) {
      throw new Error('经度必须为-180到180之间的数字');
    }
    
    if (!data.timestamp || isNaN(new Date(data.timestamp).getTime())) {
      throw new Error('时间戳不能为空且必须为有效日期');
    }
    
    if (data.accuracy && typeof data.accuracy !== 'number') {
      throw new Error('精度必须为数字');
    }
    
    if (data.speed && typeof data.speed !== 'number') {
      throw new Error('速度必须为数字');
    }
    
    if (data.altitude && typeof data.altitude !== 'number') {
      throw new Error('海拔必须为数字');
    }
    
    return true;
  }
  
  /**
   * 验证批量位置数据
   */
  validateBatchLocations(locations) {
    if (!locations || !Array.isArray(locations)) {
      throw new Error('位置数据数组不能为空');
    }
    
    if (locations.length === 0) {
      throw new Error('位置数据数组不能为空');
    }
    
    // 验证每条位置数据
    for (const location of locations) {
      this.validateLocationData(location);
    }
    
    return true;
  }
  
  /**
   * 验证设备ID
   */
  validateDeviceId(deviceId) {
    if (!deviceId || typeof deviceId !== 'string') {
      throw new Error('设备ID不能为空且必须为字符串');
    }
    
    return true;
  }
  
  /**
   * 验证时间范围
   */
  validateTimeRange(start, end) {
    if (start && isNaN(new Date(start).getTime())) {
      throw new Error('开始时间必须为有效日期');
    }
    
    if (end && isNaN(new Date(end).getTime())) {
      throw new Error('结束时间必须为有效日期');
    }
    
    if (start && end && new Date(start) > new Date(end)) {
      throw new Error('开始时间不能晚于结束时间');
    }
    
    return true;
  }
}

module.exports = new Validator();
