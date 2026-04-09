# 远程服务器信息
$serverIP = "144.202.124.80"
$serverPort = "3000"

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "检查并终止旧的服务器实例" -ForegroundColor Cyan
Write-Host "服务器: $serverIP`:$serverPort" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# 1. 检查本地是否有进程占用3000端口
Write-Host "`n[1] 检查本地端口占用情况..." -ForegroundColor Yellow
$localProcess = netstat -ano | findstr ":$serverPort"
if ($localProcess) {
    Write-Host "发现本地端口占用:" -ForegroundColor Red
    $localProcess | ForEach-Object { Write-Host "  $_" -ForegroundColor Red }
    
    # 提取PID并终止
    $pids = $localProcess | ForEach-Object { 
        $parts = $_ -split '\s+'
        $parts[$parts.Length - 1]
    } | Select-Object -Unique
    
    foreach ($pid in $pids) {
        if ($pid -and $pid -ne "0") {
            Write-Host "  正在终止PID: $pid" -ForegroundColor Yellow
            try {
                taskkill /F /PID $pid 2>$null
                Write-Host "  ✓ 已终止PID: $pid" -ForegroundColor Green
            } catch {
                Write-Host "  ✗ 无法终止PID: $pid" -ForegroundColor Red
            }
        }
    }
} else {
    Write-Host "  ✓ 本地没有进程占用端口 $serverPort" -ForegroundColor Green
}

# 2. 测试服务器连接
Write-Host "`n[2] 测试服务器连接..." -ForegroundColor Yellow
try {
    $response = Invoke-WebRequest -Uri "http://$serverIP`:$serverPort/health" -Method GET -TimeoutSec 5 -UseBasicParsing
    Write-Host "  ✓ 服务器响应: $($response.Content)" -ForegroundColor Green
    Write-Host "  ✓ 服务器运行正常" -ForegroundColor Green
} catch {
    Write-Host "  ✗ 无法连接服务器: $($_.Exception.Message)" -ForegroundColor Red
}

# 3. 检查服务器上的Node.js进程（需要SSH访问）
Write-Host "`n[3] 检查服务器上的Node.js进程..." -ForegroundColor Yellow
Write-Host "  注意: 需要SSH访问权限才能检查远程服务器" -ForegroundColor Gray
Write-Host "  请手动执行以下命令检查远程服务器:" -ForegroundColor Gray
Write-Host "    ssh root@$serverIP 'ps aux | grep node'" -ForegroundColor Cyan
Write-Host "    ssh root@$serverIP 'netstat -tlnp | grep $serverPort'" -ForegroundColor Cyan

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "检查完成" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
