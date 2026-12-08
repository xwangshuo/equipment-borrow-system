# 重建数据库：清空 data\mysql 并重新导入全量初始化数据
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')

Write-Header '重置数据库'
Write-Warn '此操作会清空所有业务数据，恢复为交付时的演示数据。'
Write-Step '按 Ctrl+C 可取消；5 秒后继续...'
Start-Sleep -Seconds 5

Stop-WebService
Stop-BackendService
Stop-MySqlService
Start-Sleep -Seconds 2

& (Join-Path $PSScriptRoot 'init-db.ps1') -Force
