/**
 * 验证位置数据
 * @param {Object} locationData - 位置数据
 * @returns {Object} 验证结果
 */
const validateLocationData = (locationData) => {
  const errors = [];
  
  // 验证deviceId
  if (!locationData.deviceId || typeof locationData.deviceId !== 'string' || locationData.deviceId.trim() === '') {
    errors.push('deviceId is required and must be a non-empty string');
  }
  
  // 验证latitude
  if (typeof locationData.latitude !== 'number' || isNaN(locationData.latitude)) {
    errors.push('latitude is required and must be a number');
  } else if (locationData.latitude < -90 || locationData.latitude > 90) {
    errors.push('latitude must be between -90 and 90');
  }
  
  // 验证longitude
  if (typeof locationData.longitude !== 'number' || isNaN(locationData.longitude)) {
    errors.push('longitude is required and must be a number');
  } else if (locationData.longitude < -180 || locationData.longitude > 180) {
    errors.push('longitude must be between -180 and 180');
  }
  
  // 验证altitude（可选）
  if (locationData.altitude !== undefined && (typeof locationData.altitude !== 'number' || isNaN(locationData.altitude))) {
    errors.push('altitude must be a number if provided');
  }
  
  // 验证speed（可选）
  if (locationData.speed !== undefined && (typeof locationData.speed !== 'number' || isNaN(locationData.speed))) {
    errors.push('speed must be a number if provided');
  }
  
  // 验证accuracy（可选）
  if (locationData.accuracy !== undefined && (typeof locationData.accuracy !== 'number' || isNaN(locationData.accuracy))) {
    errors.push('accuracy must be a number if provided');
  }
  
  // 验证timestamp（可选）
  if (locationData.timestamp) {
    const timestamp = new Date(locationData.timestamp);
    if (isNaN(timestamp.getTime())) {
      errors.push('timestamp must be a valid date if provided');
    }
  }
  
  return {
    isValid: errors.length === 0,
    errors
  };
};

/**
 * 验证批量位置数据
 * @param {Array} locations - 位置数据数组
 * @returns {Object} 验证结果
 */
const validateBatchLocationData = (locations) => {
  const errors = [];
  
  if (!Array.isArray(locations)) {
    return {
      isValid: false,
      errors: ['locations must be an array']
    };
  }
  
  if (locations.length === 0) {
    return {
      isValid: false,
      errors: ['locations array cannot be empty']
    };
  }
  
  locations.forEach((location, index) => {
    const validation = validateLocationData(location);
    if (!validation.isValid) {
      validation.errors.forEach(error => {
        errors.push(`Location ${index}: ${error}`);
      });
    }
  });
  
  return {
    isValid: errors.length === 0,
    errors
  };
};

module.exports = {
  validateLocationData,
  validateBatchLocationData
};