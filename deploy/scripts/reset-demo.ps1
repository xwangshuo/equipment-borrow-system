# 重置演示数据（只覆盖 demo- 前缀的数据，不动设备台账和账号）
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')

Write-Header '重置演示数据'
if (-not (Test-Port $script:MySQLPort)) {
    Write-Err 'MySQL 还没有启动，请先双击“启动系统.bat”。'
    exit 1
}

$sqlFile = Join-Path $script:DbDir 'demo_data_20261206.sql'
if (-not (Test-Path -LiteralPath $sqlFile)) {
    Write-Err "找不到演示数据脚本：$sqlFile"
    exit 1
}

Write-Step '写入演示数据...'
$out = Join-Path $script:LogDir 'demo-reset.out.log'
$err = Join-Path $script:LogDir 'demo-reset.err.log'
$args = @('--host=127.0.0.1', "--port=$($script:MySQLPort)", '--user=root', "--password=$($script:MySQLPassword)", $script:DBName)
$p = Start-Process -FilePath $script:MySqlExe -ArgumentList $args -RedirectStandardInput $sqlFile -RedirectStandardOutput $out -RedirectStandardError $err -NoNewWindow -Wait -PassThru
if ($p.ExitCode -ne 0) {
    Write-Err "演示数据写入失败（退出码 $($p.ExitCode)）"
    Show-LogTail $err 20
    exit 1
}
Write-Ok '演示数据已重置'
Write-Host ''
