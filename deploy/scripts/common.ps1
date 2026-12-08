# 设备借用与预约管理系统 - 公共函数
# 所有路径都尽量走 ASCII 盘符，避免 MySQL 在中文路径下初始化失败。

$ErrorActionPreference = 'Stop'

$script:Root = Split-Path -Parent $PSScriptRoot
$script:ConfigPath = Join-Path $script:Root 'config.ini'
$script:Config = @{}

if (Test-Path -LiteralPath $script:ConfigPath) {
    Get-Content -LiteralPath $script:ConfigPath -Encoding UTF8 | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith('#') -and $line.Contains('=')) {
            $key, $value = $line.Split('=', 2)
            $script:Config[$key.Trim()] = $value.Trim()
        }
    }
}

function Get-ConfigValue([string]$Name, [string]$Default) {
    if ($script:Config.ContainsKey($Name) -and $script:Config[$Name]) { return $script:Config[$Name] }
    return $Default
}

$script:MySQLPort     = [int](Get-ConfigValue 'MYSQL_PORT' '3307')
$script:RedisPort     = [int](Get-ConfigValue 'REDIS_PORT' '6380')
$script:BackendPort   = [int](Get-ConfigValue 'BACKEND_PORT' '8080')
$script:WebPort       = [int](Get-ConfigValue 'WEB_PORT' '3100')
$script:MySQLPassword = Get-ConfigValue 'MYSQL_ROOT_PASSWORD' 'root'
$script:DBName        = Get-ConfigValue 'DB_NAME' 'jeecg-boot'
$script:JavaXmx       = Get-ConfigValue 'JAVA_XMX' '1024m'

# ---------- 颜色输出 ----------
function Write-Header([string]$Text) {
    Write-Host ''
    Write-Host ('=' * 60) -ForegroundColor DarkCyan
    Write-Host ('  ' + $Text) -ForegroundColor Cyan
    Write-Host ('=' * 60) -ForegroundColor DarkCyan
}
function Write-Step([string]$Text) { Write-Host ('  ' + $Text) -ForegroundColor White }
function Write-Ok([string]$Text)   { Write-Host ('  [OK] ' + $Text) -ForegroundColor Green }
function Write-Warn([string]$Text) { Write-Host ('  [!] ' + $Text) -ForegroundColor Yellow }
function Write-Err([string]$Text)  { Write-Host ('  [X] ' + $Text) -ForegroundColor Red }

# ---------- 端口 ----------
function Test-Port([int]$Port, [int]$TimeoutMs = 900) {
    $client = New-Object Net.Sockets.TcpClient
    try {
        return $client.ConnectAsync('127.0.0.1', $Port).Wait($TimeoutMs)
    } catch {
        return $false
    } finally {
        $client.Dispose()
    }
}

function Wait-Port([int]$Port, [int]$Seconds) {
    $deadline = (Get-Date).AddSeconds($Seconds)
    while ((Get-Date) -lt $deadline) {
        if (Test-Port $Port 700) { return $true }
        Start-Sleep -Seconds 2
    }
    return $false
}

function Wait-PortClosed([int]$Port, [int]$Seconds) {
    $deadline = (Get-Date).AddSeconds($Seconds)
    while ((Get-Date) -lt $deadline) {
        if (-not (Test-Port $Port 700)) { return $true }
        Start-Sleep -Milliseconds 800
    }
    return $false
}

function Invoke-Quiet([string]$Exe, [string[]]$Arguments) {
    $out = Join-Path $script:LogDir '_native.out.log'
    $err = Join-Path $script:LogDir '_native.err.log'
    if (-not (Test-Path -LiteralPath $script:LogDir)) { New-Item -ItemType Directory -Path $script:LogDir -Force | Out-Null }
    $p = Start-Process -FilePath $Exe -ArgumentList $Arguments -WindowStyle Hidden -Wait -PassThru -RedirectStandardOutput $out -RedirectStandardError $err
    $outText = ''
    $errText = ''
    if (Test-Path -LiteralPath $out) { $outText = Get-Content -LiteralPath $out -Raw -Encoding UTF8 -ErrorAction SilentlyContinue }
    if (Test-Path -LiteralPath $err) { $errText = Get-Content -LiteralPath $err -Raw -Encoding UTF8 -ErrorAction SilentlyContinue }
    return [pscustomobject]@{ ExitCode = $p.ExitCode; Output = $outText; ErrorText = $errText }
}

function Get-PortOwner([int]$Port) {
    try {
        $conn = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction Stop | Select-Object -First 1
        if ($conn) { return [int]$conn.OwningProcess }
    } catch { }
    return 0
}

function Get-ProcessNameSafe([int]$ProcessId) {
    if (-not $ProcessId) { return '未知程序' }
    try {
        $p = Get-Process -Id $ProcessId -ErrorAction Stop
        return $p.ProcessName
    } catch { return '未知程序' }
}

function Assert-PortAvailable([int]$Port, [string]$Name) {
    $owner = Get-PortOwner $Port
    if ($owner) {
        Write-Err ("$Name 端口 $Port 已被 " + (Get-ProcessNameSafe $owner) + " (PID $owner) 占用。")
        Write-Warn '请关闭占用程序，或修改 config.ini 里的端口后重试。'
        return $false
    }
    return $true
}

function Test-OurProcess([int]$Port, [string]$CommandPattern) {
    $owner = Get-PortOwner $Port
    if (-not $owner) { return $false }
    try {
        $info = Get-CimInstance Win32_Process -Filter "ProcessId=$owner" -ErrorAction Stop
        if ($info -and $info.CommandLine -and $info.CommandLine -like "*$CommandPattern*") { return $true }
    } catch { }
    return $false
}

# ---------- ASCII 盘符 ----------
function Get-AsciiRoot {
    $root = $script:Root
    $needMap = ($root -match '[^\x00-\x7F]') -or ($root.Contains(' '))
    if (-not $needMap) { return $root }

    foreach ($letter in @('X', 'Y', 'Z', 'W', 'V', 'U')) {
        $drive = "${letter}:"
        if (Test-Path -LiteralPath "$drive\") {
            if (Test-Path -LiteralPath "$drive\_pack.marker") { return $drive }
            continue
        }
        & subst.exe $drive $root | Out-Null
        if ($LASTEXITCODE -eq 0) {
            if (Test-Path -LiteralPath "$drive\_pack.marker") { return $drive }
            return $drive
        }
    }
    throw '无法创建 ASCII 盘符映射。请把本文件夹解压到纯英文路径，例如 D:\EquipmentSystem'
}

$script:AsciiRoot = (Get-AsciiRoot).TrimEnd('\')
$script:Runtime   = Join-Path $script:AsciiRoot 'runtime'
$script:AppDir    = Join-Path $script:AsciiRoot 'app'
$script:WebDir    = Join-Path $script:AsciiRoot 'web'
$script:DbDir     = Join-Path $script:AsciiRoot 'db'
$script:DataDir   = Join-Path $script:AsciiRoot 'data'
$script:LogDir    = Join-Path $script:AsciiRoot 'logs'
$script:UploadDir = Join-Path $script:AsciiRoot 'upload'
$script:ConfigDir = Join-Path $script:AsciiRoot 'config'

$script:MySqld      = Join-Path $script:Runtime 'mysql\bin\mysqld.exe'
$script:MySqlExe    = Join-Path $script:Runtime 'mysql\bin\mysql.exe'
$script:MySqlAdmin  = Join-Path $script:Runtime 'mysql\bin\mysqladmin.exe'
$script:RedisServer = Join-Path $script:Runtime 'redis\redis-server.exe'
$script:RedisCli    = Join-Path $script:Runtime 'redis\redis-cli.exe'
$script:NginxExe    = Join-Path $script:Runtime 'nginx\nginx.exe'
$script:JavaExe     = Join-Path $script:Runtime 'jre\bin\java.exe'

$script:MyIni      = Join-Path $script:ConfigDir 'my.ini'
$script:AppYml     = Join-Path $script:ConfigDir 'application-dev.yml'
$script:RedisConf  = Join-Path $script:Runtime 'redis\redis.conf'
$script:NginxConf  = Join-Path $script:Runtime 'nginx\conf\nginx.conf'

# ---------- 配置渲染 ----------
function Render-Template([string]$Template, [string]$Output, [hashtable]$Map) {
    $text = Get-Content -LiteralPath $Template -Encoding UTF8 -Raw
    foreach ($key in $Map.Keys) {
        $text = $text.Replace('{{' + $key + '}}', [string]$Map[$key])
    }
    $dir = Split-Path -Parent $Output
    if (-not (Test-Path -LiteralPath $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    [IO.File]::WriteAllText($Output, $text, (New-Object Text.UTF8Encoding($false)))
}

function Get-TemplateMap {
    return @{
        ROOT                 = $script:AsciiRoot.Replace('\', '/')
        MYSQL_PORT           = $script:MySQLPort
        REDIS_PORT           = $script:RedisPort
        BACKEND_PORT         = $script:BackendPort
        WEB_PORT             = $script:WebPort
        MYSQL_ROOT_PASSWORD  = $script:MySQLPassword
        DB_NAME              = $script:DBName
    }
}

function Render-RuntimeConfigs {
    $map = Get-TemplateMap
    Render-Template (Join-Path $script:ConfigDir 'my.ini.template') $script:MyIni $map
    Render-Template (Join-Path $script:ConfigDir 'redis.conf.template') $script:RedisConf $map
    Render-Template (Join-Path $script:ConfigDir 'application-dev.yml.template') $script:AppYml $map
    Render-Template (Join-Path $script:ConfigDir 'nginx.conf.template') $script:NginxConf $map
}

# ---------- jar / 进程 ----------
function Get-AppJar {
    $jar = Get-ChildItem -LiteralPath $script:AppDir -Filter '*.jar' -File -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notlike '*.original' } |
        Sort-Object LastWriteTime -Descending |
        Select-Object -First 1
    if (-not $jar) { throw "app 目录里找不到后端 jar：$($script:AppDir)" }
    return $jar.FullName
}

function Save-Pid([string]$Name, [int]$ProcessId) {
    if (-not (Test-Path -LiteralPath $script:LogDir)) { New-Item -ItemType Directory -Path $script:LogDir -Force | Out-Null }
    Set-Content -LiteralPath (Join-Path $script:LogDir "$Name.pid") -Value $ProcessId -Encoding ASCII
}

function Stop-ByPidFile([string]$Name, [string]$FileName) {
    $pidFile = Join-Path $script:LogDir "$FileName.pid"
    if (-not (Test-Path -LiteralPath $pidFile)) { return }
    $processId = 0
    try { $processId = [int](Get-Content -LiteralPath $pidFile -Raw).Trim() } catch { }
    if ($processId) {
        try { Stop-Process -Id $processId -Force -ErrorAction Stop } catch { }
    }
    Remove-Item -LiteralPath $pidFile -Force -ErrorAction SilentlyContinue
}

function Ensure-RuntimeDirs {
    foreach ($dir in @($script:DataDir, $script:LogDir, $script:UploadDir, (Join-Path $script:DataDir 'tmp'), (Join-Path $script:DataDir 'redis'))) {
        if (-not (Test-Path -LiteralPath $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    }
}

function Show-LogTail([string]$Path, [int]$Lines = 20) {
    if (Test-Path -LiteralPath $Path) {
        Write-Host ''
        Write-Host '----- 日志尾部 -----' -ForegroundColor DarkGray
        Get-Content -LiteralPath $Path -Encoding UTF8 -Tail $Lines -ErrorAction SilentlyContinue | ForEach-Object {
            Write-Host ('  ' + $_) -ForegroundColor DarkGray
        }
        Write-Host '-------------------' -ForegroundColor DarkGray
    }
}

# ---------- 服务启动 ----------
function Start-MySql {
    if (Test-Port $script:MySQLPort) {
        if (Test-OurProcess $script:MySQLPort 'mysqld') { Write-Ok "MySQL 已在 $($script:MySQLPort) 端口运行"; return $true }
        Assert-PortAvailable $script:MySQLPort 'MySQL' | Out-Null
        return $false
    }
    if (-not (Test-Path -LiteralPath $script:MySqld)) { Write-Err "找不到 MySQL：$($script:MySqld)"; return $false }

    Render-Template (Join-Path $script:ConfigDir 'my.ini.template') $script:MyIni (Get-TemplateMap)
    Ensure-RuntimeDirs

    Write-Step "启动 MySQL (端口 $($script:MySQLPort))..."
    $process = Start-Process -FilePath $script:MySqld `
        -ArgumentList "--defaults-file=$($script:MyIni)", '--console' `
        -WorkingDirectory $script:AsciiRoot `
        -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput (Join-Path $script:LogDir 'mysql.out.log') `
        -RedirectStandardError (Join-Path $script:LogDir 'mysql.err.log')
    Save-Pid 'mysql' $process.Id

    if (Wait-Port $script:MySQLPort 50) { Write-Ok 'MySQL 已启动'; return $true }
    Write-Err 'MySQL 启动失败'
    Show-LogTail (Join-Path $script:LogDir 'mysql.err.log') 25
    return $false
}

function Start-Redis {
    if (Test-Port $script:RedisPort) {
        if (Test-OurProcess $script:RedisPort 'redis-server') { Write-Ok "Redis 已在 $($script:RedisPort) 端口运行"; return $true }
        Assert-PortAvailable $script:RedisPort 'Redis' | Out-Null
        return $false
    }
    if (-not (Test-Path -LiteralPath $script:RedisServer)) { Write-Err "找不到 Redis：$($script:RedisServer)"; return $false }

    Render-Template (Join-Path $script:ConfigDir 'redis.conf.template') $script:RedisConf (Get-TemplateMap)
    Ensure-RuntimeDirs

    Write-Step "启动 Redis (端口 $($script:RedisPort))..."
    $process = Start-Process -FilePath $script:RedisServer `
        -ArgumentList $script:RedisConf `
        -WorkingDirectory (Join-Path $script:Runtime 'redis') `
        -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput (Join-Path $script:LogDir 'redis.out.log') `
        -RedirectStandardError (Join-Path $script:LogDir 'redis.err.log')
    Save-Pid 'redis' $process.Id
    Start-Sleep -Seconds 1

    if (Wait-Port $script:RedisPort 15) { Write-Ok 'Redis 已启动'; return $true }
    Write-Err 'Redis 启动失败'
    Show-LogTail (Join-Path $script:LogDir 'redis.err.log') 15
    return $false
}

function Start-Backend {
    if (Test-Port $script:BackendPort) {
        if (Test-OurProcess $script:BackendPort 'jeecg-system-start') { Write-Ok "后端已在 $($script:BackendPort) 端口运行"; return $true }
        Assert-PortAvailable $script:BackendPort '后端' | Out-Null
        return $false
    }
    if (-not (Test-Path -LiteralPath $script:JavaExe)) { Write-Err "找不到 Java：$($script:JavaExe)"; return $false }

    $jar = Get-AppJar
    Ensure-RuntimeDirs
    Write-Step "启动后端 (端口 $($script:BackendPort))，首次需要 30-60 秒..."

    $javaArgs = @(
        '-Dfile.encoding=UTF-8',
        "-Djava.io.tmpdir=$($script:AsciiRoot)/data/tmp",
        "-Xmx$($script:JavaXmx)",
        '-jar', $jar,
        '--spring.profiles.active=dev',
        "--spring.config.additional-location=optional:file:$($script:AsciiRoot)/config/"
    )
    $process = Start-Process -FilePath $script:JavaExe `
        -ArgumentList $javaArgs `
        -WorkingDirectory $script:AsciiRoot `
        -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput (Join-Path $script:LogDir 'backend.out.log') `
        -RedirectStandardError (Join-Path $script:LogDir 'backend.err.log')
    Save-Pid 'backend' $process.Id

    if (Wait-Port $script:BackendPort 120) { Write-Ok '后端已启动'; return $true }
    Write-Err '后端启动失败'
    Show-LogTail (Join-Path $script:LogDir 'backend.out.log') 30
    return $false
}

function Start-Web {
    if (Test-Port $script:WebPort) {
        if (Test-OurProcess $script:WebPort 'nginx') { Write-Ok "前端已在 $($script:WebPort) 端口运行"; return $true }
        Assert-PortAvailable $script:WebPort '前端' | Out-Null
        return $false
    }
    if (-not (Test-Path -LiteralPath $script:NginxExe)) { Write-Err "找不到 nginx：$($script:NginxExe)"; return $false }

    Render-Template (Join-Path $script:ConfigDir 'nginx.conf.template') $script:NginxConf (Get-TemplateMap)
    Ensure-RuntimeDirs
    Write-Step "启动前端 (端口 $($script:WebPort))..."

    $process = Start-Process -FilePath $script:NginxExe `
        -ArgumentList @('-p', "$($script:AsciiRoot)\", '-c', 'runtime/nginx/conf/nginx.conf') `
        -WorkingDirectory $script:AsciiRoot `
        -WindowStyle Hidden -PassThru
    if ($process) { Save-Pid 'nginx' $process.Id }

    if (Wait-Port $script:WebPort 20) { Write-Ok '前端已启动'; return $true }
    Write-Err '前端启动失败'
    Show-LogTail (Join-Path $script:LogDir 'nginx-error.log') 20
    return $false
}

# ---------- 服务停止 ----------
function Stop-MySqlService {
    if (-not (Test-Port $script:MySQLPort)) { Stop-ByPidFile 'MySQL' 'mysql'; return $true }
    Write-Step '停止 MySQL...'
    if (Test-Path -LiteralPath $script:MySqlAdmin) {
        Invoke-Quiet $script:MySqlAdmin @('--host=127.0.0.1', "--port=$($script:MySQLPort)", '--user=root', "--password=$($script:MySQLPassword)", 'shutdown') | Out-Null
    }
    if (-not (Wait-PortClosed $script:MySQLPort 20)) { Stop-ByPidFile 'MySQL' 'mysql' }
    Write-Ok 'MySQL 已停止'
    return $true
}

function Stop-RedisService {
    if (-not (Test-Port $script:RedisPort)) { Stop-ByPidFile 'Redis' 'redis'; return $true }
    Write-Step '停止 Redis...'
    if (Test-Path -LiteralPath $script:RedisCli) {
        Invoke-Quiet $script:RedisCli @('-p', "$($script:RedisPort)", 'shutdown') | Out-Null
    }
    if (-not (Wait-PortClosed $script:RedisPort 10)) { Stop-ByPidFile 'Redis' 'redis' }
    Write-Ok 'Redis 已停止'
    return $true
}

function Stop-BackendService {
    Write-Step '停止后端...'
    Stop-ByPidFile '后端' 'backend'
    Start-Sleep -Seconds 2
    if (Test-Port $script:BackendPort) {
        $owner = Get-PortOwner $script:BackendPort
        if ($owner) {
            $p = Get-Process -Id $owner -ErrorAction SilentlyContinue
            if ($p -and ($p.ProcessName -like 'java*')) { Stop-Process -Id $owner -Force -ErrorAction SilentlyContinue }
        }
    }
    Write-Ok '后端已停止'
}

function Stop-WebService {
    Write-Step '停止前端...'
    if (Test-Path -LiteralPath $script:NginxExe) {
        try {
            Invoke-Quiet $script:NginxExe @('-p', "$($script:AsciiRoot)\", '-c', 'runtime/nginx/conf/nginx.conf', '-s', 'quit') | Out-Null
        } catch { }
    }
    Start-Sleep -Seconds 2
    if (Test-Port $script:WebPort) {
        Stop-ByPidFile '前端' 'nginx'
        Start-Sleep -Seconds 1
        $owner = Get-PortOwner $script:WebPort
        if ($owner) { Stop-Process -Id $owner -Force -ErrorAction SilentlyContinue }
    } else {
        Remove-Item -LiteralPath (Join-Path $script:LogDir 'nginx.pid') -Force -ErrorAction SilentlyContinue
    }
    Write-Ok '前端已停止'
}
