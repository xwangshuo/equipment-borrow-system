# 一键停止：前端 -> 后端 -> Redis -> MySQL
$ErrorActionPreference = 'Continue'
. (Join-Path $PSScriptRoot 'common.ps1')

Write-Header '设备借用与预约管理系统 - 停止'

Stop-WebService
Stop-BackendService
Stop-RedisService
Stop-MySqlService

# 如果启动时用 subst 映射了盘符，退出时解除映射
$driveFile = Join-Path $script:LogDir 'drive.txt'
if (Test-Path -LiteralPath $driveFile) {
    $drive = (Get-Content -LiteralPath $driveFile -Raw).Trim()
    if ($drive -match '^[A-Za-z]:$') {
        & subst.exe $drive /D 2>$null | Out-Null
        Remove-Item -LiteralPath $driveFile -Force -ErrorAction SilentlyContinue
    }
}

Write-Host ''
Write-Ok '系统已全部停止，可以安全关闭窗口'
Write-Host ''
