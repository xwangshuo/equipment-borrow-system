param([switch]$NoBrowser)

# 一键启动：MySQL -> Redis -> 后端 -> 前端
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')

Write-Header '设备借用与预约管理系统 - 启动'
Write-Step "安装目录：$($script:Root)"
Ensure-RuntimeDirs
Render-RuntimeConfigs

$required = @(
    @{ Path = $script:MySqld; Name = 'MySQL 主程序' },
    @{ Path = $script:MySqlExe; Name = 'MySQL 客户端' },
    @{ Path = $script:RedisServer; Name = 'Redis' },
    @{ Path = $script:NginxExe; Name = 'Nginx' },
    @{ Path = $script:JavaExe; Name = 'Java 运行时' }
)
foreach ($item in $required) {
    if (-not (Test-Path -LiteralPath $item.Path)) {
        Write-Err ("缺少" + $item.Name + "：" + $item.Path)
        Write-Step '请确认压缩包已完整解压，不要只复制 exe 或单独移动某个目录。'
        exit 1
    }
}
Get-AppJar | Out-Null

if (-not (Test-Path -LiteralPath (Join-Path $script:DataDir 'mysql\mysql'))) {
    Write-Step '检测到首次运行，正在初始化数据库（约 1 分钟）...'
    & (Join-Path $PSScriptRoot 'init-db.ps1')
}

if (-not (Start-MySql))  { exit 1 }
if (-not (Start-Redis))  { exit 1 }
if (-not (Start-Backend)) { exit 1 }
if (-not (Start-Web))    { exit 1 }

Write-Header '启动完成'
Write-Host ''
Write-Host ("  访问地址 : http://localhost:$($script:WebPort)") -ForegroundColor Green
Write-Host  '  管理员   : admin / 见 管理员口令.md' -ForegroundColor Green
Write-Host  '  学生账号 : eqstudent / 123456' -ForegroundColor Gray
Write-Host  '  教师账号 : eqteacher / 123456' -ForegroundColor Gray
Write-Host ''
Write-Host  '  关闭系统 : 双击“停止系统.bat”' -ForegroundColor Yellow
Write-Host  '  查看账号 : 双击“账号一览.md”或用记事本打开' -ForegroundColor DarkGray
Write-Host  ("  运行日志 : " + $script:LogDir) -ForegroundColor DarkGray
Write-Host ''

if (-not $NoBrowser -and (Test-Port $script:WebPort)) {
    Start-Process ("http://localhost:" + $script:WebPort)
}
