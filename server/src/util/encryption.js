/**
 * 加密工具
 */

const crypto = require('crypto');
const config = require('../config');

class EncryptionUtil {
  constructor() {
    this.key = crypto.createHash('sha256').update(config.encryption.key).digest('base64').substr(0, 32);
    this.iv = crypto.randomBytes(16);
  }
  
  /**
   * 加密数据
   */
  encrypt(data) {
    try {
      const cipher = crypto.createCipheriv(config.encryption.algorithm, this.key, this.iv);
      let encrypted = cipher.update(JSON.stringify(data), 'utf8', 'base64');
      encrypted += cipher.final('base64');
      return {
        iv: this.iv.toString('base64'),
        data: encrypted
      };
    } catch (error) {
      console.error('加密失败:', error);
      throw error;
    }
  }
  
  /**
   * 解密数据
   */
  decrypt(encryptedData) {
    try {
      const iv = Buffer.from(encryptedData.iv, 'base64');
      const cipher = crypto.createDecipheriv(config.encryption.algorithm, this.key, iv);
      let decrypted = cipher.update(encryptedData.data, 'base64', 'utf8');
      decrypted += cipher.final('utf8');
      return JSON.parse(decrypted);
    } catch (error) {
      console.error('解密失败:', error);
      throw error;
    }
  }
  
  /**
   * 生成随机密钥
   */
  generateKey() {
    return crypto.randomBytes(32).toString('base64');
  }
}

module.exports = new EncryptionUtil();
