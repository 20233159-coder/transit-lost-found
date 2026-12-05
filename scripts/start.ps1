param([ValidateRange(1024, 65535)][int]$Port = 8088, [switch]$Build)
. (Join-Path $PSScriptRoot 'common.ps1')
Import-ProjectEnvironment
New-Item -ItemType Directory -Path $script:LocalDir -Force | Out-Null
$running = Get-ManagedServer
if ($running) {
    if (Test-ServerReady -Port $running.port) { Write-Output "Server is already ready: http://localhost:$($running.port)"; return }
    throw 'The project server process exists but is not ready. Check .local/server.log and run stop.ps1 before restarting.'
}
if ($Build -or !(Test-Path -LiteralPath $script:JarPath)) { & (Join-Path $PSScriptRoot 'maven.ps1') '-DskipTests' 'package' }
if (!(Test-Path -LiteralPath $script:JarPath)) { throw 'The application JAR was not produced.' }
if (Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue) { throw "Port $Port is already in use. Use -Port with an unused port." }
$javaPath = Join-Path $env:JAVA_HOME 'bin\java.exe'
$stdout = Join-Path $script:LocalDir 'server.log'
$stderr = Join-Path $script:LocalDir 'server-error.log'
$javaArgs = @('-Dfile.encoding=UTF-8', '-jar', ('"' + $script:JarPath + '"'), '--server.address=127.0.0.1', "--server.port=$Port")
$serverProcess = Start-Process -FilePath $javaPath -ArgumentList $javaArgs -WorkingDirectory $script:ProjectRoot -WindowStyle Hidden -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru
$state = @{ pid = $serverProcess.Id; javaPath = $javaPath; jarPath = $script:JarPath; startedAt = $serverProcess.StartTime.ToUniversalTime().ToString('o'); port = $Port }
$state | ConvertTo-Json | Set-Content -LiteralPath $script:ServerStatePath -Encoding UTF8
for ($attempt = 0; $attempt -lt 60; $attempt++) {
    if ($serverProcess.HasExited) { throw 'The server stopped during startup. Check .local/server.log and .local/server-error.log.' }
    if (Test-ServerReady -Port $Port) { Write-Output "Server is ready: http://localhost:$Port"; return }
    Start-Sleep -Seconds 1
    $serverProcess.Refresh()
}
throw 'The server did not become ready within the startup limit. Check .local/server.log and .local/server-error.log.'
