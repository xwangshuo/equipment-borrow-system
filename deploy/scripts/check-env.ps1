# 环境自检：检查文件、版本、端口和磁盘空间
$ErrorActionPreference = 'Continue'
. (Join-Path $PSScriptRoot 'common.ps1')

Write-Header '设备借用与预约管理系统 - 环境自检'

Write-Step "安装目录：$($script:Root)"
Write-Step "程序识别路径：$($script:AsciiRoot)"
Write-Step ("操作系统：" + [Environment]::OSVersion.VersionString)
$free = [math]::Round((Get-PSDrive -Name ($script:Root.Substring(0, 1))).Free / 1GB, 1)
Write-Step "安装盘剩余空间：$free GB"
if ($free -lt 2) { Write-Warn '磁盘剩余空间低于 2GB，数据库初始化可能失败' } else { Write-Ok '磁盘空间充足' }
Write-Host ''

Write-Step '检查运行文件...'
$files = @(
    @{ Path = $script:MySqld; Name = 'MySQL 主程序' },
    @{ Path = $script:MySqlExe; Name = 'MySQL 客户端' },
    @{ Path = $script:MySqlAdmin; Name = 'MySQL 管理工具' },
    @{ Path = $script:RedisServer; Name = 'Redis 服务' },
    @{ Path = $script:RedisCli; Name = 'Redis 客户端' },
    @{ Path = $script:NginxExe; Name = 'Nginx' },
    @{ Path = $script:JavaExe; Name = 'Java 运行时' }
)
$allOk = $true
foreach ($item in $files) {
    if (Test-Path -LiteralPath $item.Path) { Write-Ok $item.Name }
    else { Write-Err ("缺少" + $item.Name + "：" + $item.Path); $allOk = $false }
}
try {
    $jar = Get-AppJar
    Write-Ok ("后端程序：" + (Split-Path $jar -Leaf))
} catch {
    Write-Err $_.Exception.Message
    $allOk = $false
}
if (Test-Path -LiteralPath (Join-Path $script:WebDir 'index.html')) { Write-Ok '前端页面：web\index.html' }
else { Write-Err '前端页面缺失：web\index.html'; $allOk = $false }

Write-Host ''
Write-Step '检查版本...'
$r = Invoke-Quiet $script:JavaExe @('-version')
$javaVersion = (($r.ErrorText + $r.Output) -split "\r?\n" | Where-Object { $_.Trim() } | Select-Object -First 1)
Write-Ok ("Java：" + $javaVersion)
$r = Invoke-Quiet $script:MySqld @('--version')
$mysqlVersion = (($r.Output + $r.ErrorText) -split "\r?\n" | Where-Object { $_.Trim() } | Select-Object -First 1)
Write-Ok ("MySQL：" + $mysqlVersion)
$r = Invoke-Quiet $script:NginxExe @('-v')
$nginxVersion = (($r.ErrorText + $r.Output) -split "\r?\n" | Where-Object { $_.Trim() } | Select-Object -First 1)
Write-Ok ("Nginx：" + $nginxVersion)
$r = Invoke-Quiet $script:RedisServer @('--version')
$redisVersion = (($r.Output + $r.ErrorText) -split "\r?\n" | Where-Object { $_.Trim() } | Select-Object -First 1)
Write-Ok ("Redis：" + $redisVersion)

Write-Host ''
Write-Step '检查端口...'
$ports = @(
    @{ Port = $script:MySQLPort; Name = 'MySQL' },
    @{ Port = $script:RedisPort; Name = 'Redis' },
    @{ Port = $script:BackendPort; Name = '后端' },
    @{ Port = $script:WebPort; Name = '前端' }
)
foreach ($p in $ports) {
    $owner = Get-PortOwner $p.Port
    if (-not $owner) {
        Write-Ok ("$($p.Name) 端口 $($p.Port)：空闲")
    } else {
        $processName = Get-ProcessNameSafe $owner
        Write-Warn ("$($p.Name) 端口 $($p.Port)：被 $processName (PID $owner) 占用")
    }
}

Write-Host ''
Write-Step '检查数据库状态...'
if (Test-Path -LiteralPath (Join-Path $script:DataDir 'mysql\mysql')) {
    Write-Ok '数据库已初始化'
} else {
    Write-Warn '数据库尚未初始化，首次双击“启动系统.bat”会自动完成'
}
if (Test-Path -LiteralPath $script:MyIni) { Write-Ok 'MySQL 配置文件已生成' } else { Write-Warn 'MySQL 配置文件尚未生成（首次启动会自动生成）' }

Write-Host ''
if ($allOk) { Write-Ok '自检通过，可以双击“启动系统.bat”' }
else { Write-Err '自检发现问题，请按上面提示补齐文件或修改配置' }
Write-Host ''
