const mongoose = require('mongoose');

const deviceSchema = new mongoose.Schema({
  deviceId: {
    type: String,
    required: true,
    unique: true
  },
  name: {
    type: String,
    default: 'Unknown Device'
  },
  lastLocation: {
    type: mongoose.Schema.Types.ObjectId,
    ref: 'Location'
  },
  lastOnline: {
    type: Date,
    default: Date.now
  },
  status: {
    type: String,
    enum: ['online', 'offline'],
    default: 'offline'
  },
  createdAt: {
    type: Date,
    default: Date.now
  },
  updatedAt: {
    type: Date,
    default: Date.now
  }
});

// 自动更新updatedAt字段
deviceSchema.pre('save', function(next) {
  this.updatedAt = new Date();
  next();
});

const Device = mongoose.model('Device', deviceSchema);

module.exports = Device;