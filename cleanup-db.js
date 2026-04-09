const mongoose = require('mongoose');

const MONGODB_URI = process.env.MONGODB_URI || 'mongodb://localhost:27017/gps-tracking';

async function cleanupDatabase() {
  try {
    // 连接数据库
    await mongoose.connect(MONGODB_URI);
    console.log('MongoDB 连接成功');

    // 获取所有集合
    const collections = await mongoose.connection.db.listCollections().toArray();
    console.log('数据库中的集合:', collections.map(c => c.name));

    // 删除所有集合中的数据
    for (const collection of collections) {
      const collectionName = collection.name;
      await mongoose.connection.db.collection(collectionName).deleteMany({});
      console.log(`集合 ${collectionName} 中的数据已清空`);
    }

    console.log('数据库清理完成');
  } catch (error) {
    console.error('清理数据库失败:', error);
  } finally {
    await mongoose.connection.close();
    console.log('数据库连接已关闭');
  }
}

// 执行清理
cleanupDatabase();
