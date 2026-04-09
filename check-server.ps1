# 远程服务器信息
$serverIP = "144.202.124.80"
$serverPort = "3000"

Write-Host "========================================"
Write-Host "检查并终止旧的服务器实例"
Write-Host "服务器: $serverIP`:$serverPort"
Write-Host "========================================"

# 1. 检查本地是否有进程占用3000端口
Write-Host ""
Write-Host "[1] 检查本地端口占用情况..."
$localProcess = netstat -ano | findstr ":$serverPort"
if ($localProcess) {
    Write-Host "发现本地端口占用:"
    $localProcess | ForEach-Object { Write-Host "  $_" }
    
    # 提取PID并终止
    $pids = $localProcess | ForEach-Object { 
        $parts = $_ -split '\s+'
        $parts[$parts.Length - 1]
    } | Select-Object -Unique
    
    foreach ($pid in $pids) {
        if ($pid -and $pid -ne "0") {
            Write-Host "  正在终止PID: $pid"
            try {
                taskkill /F /PID $pid
                Write-Host "  已终止PID: $pid"
            } catch {
                Write-Host "  无法终止PID: $pid"
            }
        }
    }
} else {
    Write-Host "  本地没有进程占用端口 $serverPort"
}

# 2. 测试服务器连接
Write-Host ""
Write-Host "[2] 测试服务器连接..."
try {
    $response = Invoke-WebRequest -Uri "http://$serverIP`:$serverPort/health" -Method GET -TimeoutSec 5 -UseBasicParsing
    Write-Host "  服务器响应: $($response.Content)"
    Write-Host "  服务器运行正常"
} catch {
    Write-Host "  无法连接服务器: $($_.Exception.Message)"
}

# 3. 检查服务器上的Node.js进程（需要SSH访问）
Write-Host ""
Write-Host "[3] 检查服务器上的Node.js进程..."
Write-Host "  注意: 需要SSH访问权限才能检查远程服务器"
Write-Host "  请手动执行以下命令检查远程服务器:"
Write-Host "    ssh root@$serverIP 'ps aux | grep node'"
Write-Host "    ssh root@$serverIP 'netstat -tlnp | grep $serverPort'"

Write-Host ""
Write-Host "========================================"
Write-Host "检查完成"
Write-Host "========================================"
