param([switch]$Force)

# 首次运行：初始化便携 MySQL 数据目录并导入全量数据
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'common.ps1')

Write-Header '初始化数据库（只需第一次运行）'
Ensure-RuntimeDirs

$dataMySql = Join-Path $script:DataDir 'mysql'
$initializedMarker = Join-Path $dataMySql 'mysql'

if (Test-Path -LiteralPath $initializedMarker) {
    if (-not $Force) {
        Write-Ok '数据库已经初始化，无需重复执行'
        Write-Step '如需清空重来，请双击“重置数据库.bat”'
        return
    }
    Write-Warn '正在重建数据库，原有业务数据会全部清空...'
    if (Test-Port $script:MySQLPort) { Stop-MySqlService | Out-Null }
    Start-Sleep -Seconds 3
    Remove-Item -LiteralPath $dataMySql -Recurse -Force
}

if (-not (Test-Path -LiteralPath $script:MySqld)) {
    Write-Err "找不到 MySQL 程序：$($script:MySqld)"
    Write-Step '请确认压缩包完整解压，runtime\mysql 目录不能缺失。'
    exit 1
}

Write-Step '生成 MySQL 配置...'
Render-Template (Join-Path $script:ConfigDir 'my.ini.template') $script:MyIni (Get-TemplateMap)

New-Item -ItemType Directory -Path $dataMySql -Force | Out-Null
New-Item -ItemType Directory -Path (Join-Path $script:DataDir 'tmp') -Force | Out-Null

Write-Step '初始化 MySQL 数据目录（约 10-30 秒）...'
$initOut = Join-Path $script:LogDir 'mysql-init.out.log'
$initErr = Join-Path $script:LogDir 'mysql-init.err.log'
$process = Start-Process -FilePath $script:MySqld `
    -ArgumentList "--defaults-file=$($script:MyIni)", '--initialize-insecure', '--console' `
    -WorkingDirectory $script:AsciiRoot `
    -NoNewWindow -Wait -PassThru `
    -RedirectStandardOutput $initOut `
    -RedirectStandardError $initErr

if ($process.ExitCode -ne 0) {
    Write-Err "MySQL 初始化失败（退出码 $($process.ExitCode)）"
    Show-LogTail $initErr 30
    exit 1
}
Write-Ok 'MySQL 数据目录已创建'

Write-Step '创建数据库账号与库...'
$initUserSql = Join-Path $script:ConfigDir 'mysql-init-users.sql'
Render-Template (Join-Path $script:ConfigDir 'mysql-init-users.sql.template') $initUserSql (Get-TemplateMap)

$mysqlProcess = Start-Process -FilePath $script:MySqld `
    -ArgumentList "--defaults-file=$($script:MyIni)", "--init-file=$initUserSql", '--console' `
    -WorkingDirectory $script:AsciiRoot `
    -WindowStyle Hidden -PassThru `
    -RedirectStandardOutput (Join-Path $script:LogDir 'mysql.out.log') `
    -RedirectStandardError (Join-Path $script:LogDir 'mysql.err.log')
Save-Pid 'mysql' $mysqlProcess.Id

if (-not (Wait-Port $script:MySQLPort 50)) {
    Write-Err 'MySQL 启动失败，无法继续初始化'
    Show-LogTail (Join-Path $script:LogDir 'mysql.err.log') 30
    exit 1
}
Write-Ok 'MySQL 已启动'

# 等 init-file 执行完再连接
Start-Sleep -Seconds 3
$checkBase = @('--host=127.0.0.1', "--port=$($script:MySQLPort)", '--user=root', "--password=$($script:MySQLPassword)")

$probe = Invoke-Quiet $script:MySqlExe ($checkBase + @('-e', 'SELECT 1;'))
if ($probe.ExitCode -ne 0) {
    Write-Err 'root 账号创建失败，请查看 logs\mysql.err.log'
    Show-LogTail (Join-Path $script:LogDir 'mysql.err.log') 20
    exit 1
}

Write-Step '导入系统数据（约 8 MB，20-40 秒）...'
$sqlFile = Join-Path $script:DbDir 'jeecg-boot-init.sql'
if (-not (Test-Path -LiteralPath $sqlFile)) {
    Write-Err "找不到数据库脚本：$sqlFile"
    exit 1
}

$importOut = Join-Path $script:LogDir 'db-import.out.log'
$importErr = Join-Path $script:LogDir 'db-import.err.log'
$importArgs = @('--host=127.0.0.1', "--port=$($script:MySQLPort)", '--user=root', "--password=$($script:MySQLPassword)", $script:DBName)
$importProcess = Start-Process -FilePath $script:MySqlExe `
    -ArgumentList $importArgs `
    -RedirectStandardInput $sqlFile `
    -RedirectStandardOutput $importOut `
    -RedirectStandardError $importErr `
    -NoNewWindow -Wait -PassThru

if ($importProcess.ExitCode -ne 0) {
    Write-Err "数据导入失败（退出码 $($importProcess.ExitCode)）"
    Show-LogTail $importErr 30
    exit 1
}

$countResult = Invoke-Quiet $script:MySqlExe ($checkBase + @('-N', '-e', "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='$($script:DBName)';"))
$tableCount = 0
foreach ($line in ($countResult.Output -split "\r?\n")) {
    if ($line.Trim() -match '^\d+$') { $tableCount = [int]$line.Trim(); break }
}

if ($tableCount -ge 100) {
    Write-Ok "数据导入完成：$tableCount 张表"
    Write-Step '数据库已就绪，可直接双击“启动系统.bat”。'
} else {
    Write-Err '数据导入后校验失败，请查看 logs\db-import.err.log'
    Show-LogTail $importErr 20
    exit 1
}

Remove-Item -LiteralPath $initUserSql -Force -ErrorAction SilentlyContinue
Write-Host ''
