#!/usr/bin/env node

/**
 * 位置数据上传测试脚本
 * 用于模拟手机端的位置数据上传功能
 * 可以测试生产环境的服务端
 */

const axios = require('axios');
const crypto = require('crypto');

// 配置参数
const config = {
  serverUrl: 'http://144.202.124.80:3000', // 生产环境服务器地址
  deviceId: crypto.randomUUID(), // 生成随机设备ID
  timeout: 30000 // 超时时间（毫秒）
};

/**
 * 生成模拟位置数据
 */
function generateLocationData() {
  return {
    deviceId: config.deviceId,
    latitude: 24.9641375 + (Math.random() - 0.5) * 0.01, // 随机生成附近位置
    longitude: 102.6631893 + (Math.random() - 0.5) * 0.01,
    timestamp: Date.now(),
    accuracy: 3.79,
    speed: 1.129325 + Math.random() * 2,
    altitude: 1858.34765625
  };
}

/**
 * 上传单条位置数据
 */
async function uploadSingleLocation() {
  try {
    console.log('========================================');
    console.log('开始测试单条位置数据上传');
    console.log('设备ID:', config.deviceId);
    console.log('服务器地址:', config.serverUrl);
    
    const locationData = generateLocationData();
    console.log('位置数据:', JSON.stringify(locationData, null, 2));
    
    const response = await axios.post(
      `${config.serverUrl}/api/locations/upload`,
      locationData,
      {
        timeout: config.timeout,
        headers: {
          'Content-Type': 'application/json'
        }
      }
    );
    
    console.log('✓ 上传成功');
    console.log('响应:', JSON.stringify(response.data, null, 2));
    console.log('========================================');
    return true;
  } catch (error) {
    console.error('✗ 上传失败');
    console.error('错误:', error.message);
    if (error.response) {
      console.error('响应状态:', error.response.status);
      console.error('响应数据:', error.response.data);
    }
    console.log('========================================');
    return false;
  }
}

/**
 * 上传批量位置数据
 */
async function uploadBatchLocations() {
  try {
    console.log('========================================');
    console.log('开始测试批量位置数据上传');
    console.log('设备ID:', config.deviceId);
    console.log('服务器地址:', config.serverUrl);
    
    // 生成3条位置数据
    const locations = [];
    for (let i = 0; i < 3; i++) {
      locations.push(generateLocationData());
    }
    
    console.log('批量数据:', JSON.stringify({ locations }, null, 2));
    
    const response = await axios.post(
      `${config.serverUrl}/api/locations/upload/batch`,
      { locations },
      {
        timeout: config.timeout,
        headers: {
          'Content-Type': 'application/json'
        }
      }
    );
    
    console.log('✓ 批量上传成功');
    console.log('响应:', JSON.stringify(response.data, null, 2));
    console.log('========================================');
    return true;
  } catch (error) {
    console.error('✗ 批量上传失败');
    console.error('错误:', error.message);
    if (error.response) {
      console.error('响应状态:', error.response.status);
      console.error('响应数据:', error.response.data);
    }
    console.log('========================================');
    return false;
  }
}

/**
 * 测试健康检查接口
 */
async function testHealthCheck() {
  try {
    console.log('========================================');
    console.log('测试健康检查接口');
    console.log('服务器地址:', config.serverUrl);
    
    const response = await axios.get(
      `${config.serverUrl}/health`,
      {
        timeout: config.timeout
      }
    );
    
    console.log('✓ 健康检查成功');
    console.log('响应:', JSON.stringify(response.data, null, 2));
    console.log('========================================');
    return true;
  } catch (error) {
    console.error('✗ 健康检查失败');
    console.error('错误:', error.message);
    if (error.response) {
      console.error('响应状态:', error.response.status);
      console.error('响应数据:', error.response.data);
    }
    console.log('========================================');
    return false;
  }
}

/**
 * 主函数
 */
async function main() {
  console.log('GPS位置数据上传测试脚本');
  console.log('========================================');
  
  // 测试健康检查
  const healthCheckSuccess = await testHealthCheck();
  
  if (healthCheckSuccess) {
    // 测试单条上传
    await uploadSingleLocation();
    
    // 测试批量上传
    await uploadBatchLocations();
  }
  
  console.log('测试完成');
}

// 运行测试
main();
