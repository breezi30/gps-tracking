// 全局变量
let map;
let currentDevice = null;
let markers = [];
let polyline = null;

// 计算点到直线的距离
function distanceToLine(point, lineStart, lineEnd) {
    const A = point[0] - lineStart[0];
    const B = point[1] - lineStart[1];
    const C = lineEnd[0] - lineStart[0];
    const D = lineEnd[1] - lineStart[1];
    return Math.abs(A * D - B * C) / Math.sqrt(C * C + D * D);
}

// 轨迹简化函数 (Douglas-Peucker算法)
function simplifyPath(points, epsilon) {
    if (points.length <= 2) return points;
    let maxDist = 0, maxIndex = 0;
    for (let i = 1; i < points.length - 1; i++) {
        const dist = distanceToLine(points[i], points[0], points[points.length - 1]);
        if (dist > maxDist) {
            maxDist = dist;
            maxIndex = i;
        }
    }
    if (maxDist > epsilon) {
        const left = simplifyPath(points.slice(0, maxIndex + 1), epsilon);
        const right = simplifyPath(points.slice(maxIndex), epsilon);
        return [...left.slice(0, -1), ...right];
    } else {
        return [points[0], points[points.length - 1]];
    }
}

// 移动平均平滑函数
function smoothPath(points, windowSize = 3) {
    const smoothed = [];
    for (let i = 0; i < points.length; i++) {
        let sumLat = 0, sumLng = 0, count = 0;
        for (let j = Math.max(0, i - windowSize); j <= Math.min(points.length - 1, i + windowSize); j++) {
            sumLat += points[j][0];
            sumLng += points[j][1];
            count++;
        }
        smoothed.push([sumLat / count, sumLng / count]);
    }
    return smoothed;
}

// 初始化地图
function initMap() {
    // 创建地图实例，中心点设为中国北京，禁用默认控件
    map = L.map('map', {
        zoomControl: false, // 禁用默认缩放控件
        minZoom: 3,
        maxZoom: 18,
        attributionControl: true
    }).setView([39.9042, 116.4074], 12);
    
    // 添加底图图层，使用适当的 tiles 配置
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors',
        maxZoom: 18,
        tileSize: 512,
        zoomOffset: -1,
        className: 'map-tiles'
    }).addTo(map);
    
    // 添加自定义缩放控件到右下角
    L.control.zoom({
        position: 'bottomright'
    }).addTo(map);
    
    // 优化地图拖动性能
    map.options.inertia = true;
    map.options.inertiaDeceleration = 3000;
    map.options.inertiaMaxSpeed = 1500;
    map.options.zoomSnap = 0.5;
}

// 获取设备列表
async function getDevices() {
    try {
        const response = await fetch('/api/locations/devices');
        if (!response.ok) {
            throw new Error('Failed to fetch devices');
        }
        const data = await response.json();
        return data.data;
    } catch (error) {
        console.error('Error fetching devices:', error);
        return [];
    }
}

// 渲染设备列表
function renderDeviceList(devices) {
    const deviceList = document.getElementById('deviceList');
    deviceList.innerHTML = '';
    
    if (devices.length === 0) {
        deviceList.innerHTML = '<p class="text-center text-muted">暂无设备</p>';
        return;
    }
    
    devices.forEach(device => {
        const deviceItem = document.createElement('div');
        deviceItem.className = 'device-item';
        deviceItem.dataset.deviceId = device.deviceId;
        
        deviceItem.innerHTML = `
            <h4>${device.deviceName}</h4>
            <p>设备ID: ${device.deviceId}</p>
            <p>状态: ${device.status}</p>
        `;
        
        deviceItem.addEventListener('click', () => {
            selectDevice(device);
        });
        
        deviceList.appendChild(deviceItem);
    });
}

// 选择设备
function selectDevice(device) {
    // 移除之前选中设备的active类
    document.querySelectorAll('.device-item').forEach(item => {
        item.classList.remove('active');
    });
    
    // 添加当前选中设备的active类
    document.querySelector(`.device-item[data-device-id="${device.deviceId}"]`).classList.add('active');
    
    currentDevice = device;
    
    // 在移动设备上，选择设备后自动关闭侧边栏
    const sidebar = document.querySelector('.sidebar');
    if (sidebar.classList.contains('sidebar-mobile-visible')) {
        sidebar.classList.remove('sidebar-mobile-visible');
    }
}



// 显示当前位置
async function showCurrentLocation() {
    if (!currentDevice) {
        alert('请先选择一个设备');
        return;
    }
    
    try {
        const response = await fetch(`/api/locations/current/${currentDevice.deviceId}`);
        if (!response.ok) {
            throw new Error('Failed to fetch current location');
        }
        const data = await response.json();
        const location = data.data;
        
        // 清除之前的标记
        clearMarkers();
        
        // 添加新标记，使用优化的图标
        const marker = L.marker([location.latitude, location.longitude], {
            icon: L.icon({
                iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
                shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
                iconSize: [25, 41],
                iconAnchor: [12, 41],
                popupAnchor: [1, -34],
                shadowSize: [41, 41],
                shadowAnchor: [12, 41]
            })
        }).addTo(map);
        
        // 简化弹出内容，减少DOM元素
        marker.bindPopup(`
            <b>${currentDevice.deviceName}</b><br>
            位置: ${location.latitude.toFixed(4)}, ${location.longitude.toFixed(4)}<br>
            时间: ${new Date(location.timestamp).toLocaleString()}
        `).openPopup();
        
        markers.push(marker);
        
        // 移动地图到当前位置，使用动画效果
        map.setView([location.latitude, location.longitude], 15, { animate: true, duration: 0.5 });
    } catch (error) {
        console.error('Error fetching current location:', error);
        alert('获取当前位置失败');
    }
}

// 显示历史轨迹
async function showHistoryTrack() {
    if (!currentDevice) {
        alert('请先选择一个设备');
        return;
    }
    
    const startDate = document.getElementById('startDate').value;
    const endDate = document.getElementById('endDate').value;
    
    try {
        let url = `/api/locations/history/${currentDevice.deviceId}`;
        if (startDate || endDate) {
            url += '?';
            if (startDate) url += `start=${startDate}&`;
            if (endDate) url += `end=${endDate}&`;
            url = url.slice(0, -1); // 移除最后一个&符号
        }
        
        const response = await fetch(url);
        if (!response.ok) {
            throw new Error('Failed to fetch history track');
        }
        const data = await response.json();
        const locations = data.data;
        
        // 清除之前的标记和轨迹
        clearMarkers();
        clearPolyline();
        
        if (locations.length === 0) {
            alert('该时间段内无历史轨迹数据');
            return;
        }
        
        // 创建轨迹点数组
        const latlngs = locations.map(location => [location.latitude, location.longitude]);
        
        // 简化轨迹
        const simplifiedLatlngs = simplifyPath(latlngs, 0.001);
        
        // 平滑轨迹
        const smoothedLatlngs = smoothPath(simplifiedLatlngs);
        
        // 添加轨迹线，使用平滑后的轨迹点
        polyline = L.polyline(smoothedLatlngs, {
            color: 'blue',
            weight: 3,
            opacity: 0.7,
            smoothFactor: 1
        }).addTo(map);
        
        // 添加起点和终点标记
        const startMarker = L.marker(smoothedLatlngs[0], {
            icon: L.icon({
                iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
                shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
                iconSize: [25, 41],
                iconAnchor: [12, 41],
                popupAnchor: [1, -34],
                shadowSize: [41, 41],
                shadowAnchor: [12, 41]
            })
        }).addTo(map);
        startMarker.bindPopup(`
            <b>起点</b><br>
            时间: ${new Date(locations[0].timestamp).toLocaleString()}
        `);
        
        const endMarker = L.marker(smoothedLatlngs[smoothedLatlngs.length - 1], {
            icon: L.icon({
                iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
                shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
                iconSize: [25, 41],
                iconAnchor: [12, 41],
                popupAnchor: [1, -34],
                shadowSize: [41, 41],
                shadowAnchor: [12, 41]
            })
        }).addTo(map);
        endMarker.bindPopup(`
            <b>终点</b><br>
            时间: ${new Date(locations[locations.length - 1].timestamp).toLocaleString()}
        `).openPopup();
        
        markers.push(startMarker, endMarker);
        
        // 调整地图视图以显示整个轨迹，使用动画效果
        map.fitBounds(polyline.getBounds(), { padding: [20, 20], animate: true, duration: 0.5 });
    } catch (error) {
        console.error('Error fetching history track:', error);
        alert('获取历史轨迹失败');
    }
}

// 清除标记
function clearMarkers() {
    markers.forEach(marker => map.removeLayer(marker));
    markers = [];
}

// 清除轨迹线
function clearPolyline() {
    if (polyline) {
        map.removeLayer(polyline);
        polyline = null;
    }
}

// 初始化汉堡菜单
function initMobileMenu() {
    // 创建汉堡菜单按钮
    const menuButton = document.createElement('button');
    menuButton.id = 'menuButton';
    menuButton.className = 'btn btn-primary d-md-none';
    menuButton.innerHTML = '☰ 设备列表';
    
    // 将按钮添加到控制面板的controls容器中
    const controls = document.querySelector('.controls');
    controls.insertBefore(menuButton, controls.firstChild);
    
    // 切换侧边栏显示/隐藏
    menuButton.addEventListener('click', () => {
        const sidebar = document.querySelector('.sidebar');
        sidebar.classList.toggle('sidebar-mobile-visible');
    });
}



// 初始化应用
async function initApp() {
    initMap();
    initMobileMenu();
    
    // 加载设备列表
    const devices = await getDevices();
    renderDeviceList(devices);
    
    // 绑定事件
    document.getElementById('refreshDevices').addEventListener('click', async () => {
        const devices = await getDevices();
        renderDeviceList(devices);
    });
    
    document.getElementById('showCurrentLocation').addEventListener('click', showCurrentLocation);
    document.getElementById('showHistoryTrack').addEventListener('click', () => {
        // 设置默认时间范围为过去24小时
        const end = new Date();
        const start = new Date(end.getTime() - 24 * 60 * 60 * 1000);
        
        document.getElementById('startDate').value = start.toISOString().slice(0, 16);
        document.getElementById('endDate').value = end.toISOString().slice(0, 16);
        
        // 显示历史轨迹弹窗
        const modal = new bootstrap.Modal(document.getElementById('historyTrackModal'));
        modal.show();
    });
    
    // 绑定确定按钮事件
    document.getElementById('confirmHistoryTrack').addEventListener('click', async () => {
        // 执行历史轨迹查询
        await showHistoryTrack();
        
        // 关闭弹窗
        const modal = bootstrap.Modal.getInstance(document.getElementById('historyTrackModal'));
        modal.hide();
    });
    
    // 设置默认时间范围为过去24小时
    const end = new Date();
    const start = new Date(end.getTime() - 24 * 60 * 60 * 1000);
    
    document.getElementById('startDate').value = start.toISOString().slice(0, 16);
    document.getElementById('endDate').value = end.toISOString().slice(0, 16);
}

// 页面加载完成后初始化应用
window.onload = initApp;