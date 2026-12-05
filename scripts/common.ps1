$ErrorActionPreference = 'Stop'
$script:ProjectRoot = Split-Path -Parent $PSScriptRoot
$script:LocalDir = Join-Path $script:ProjectRoot '.local'
$script:ServerStatePath = Join-Path $script:LocalDir 'server.json'
$script:JarPath = Join-Path $script:ProjectRoot 'target\transit-lost-found-1.0.0.jar'

function Read-ProjectEnv([string]$Path) {
    if (!(Test-Path -LiteralPath $Path)) { throw "Missing local settings: $Path. Run setup-tools.ps1 and setup-oracle.ps1 first." }
    $settings = @{}
    Get-Content -LiteralPath $Path -Encoding UTF8 | ForEach-Object {
        if ($_.Trim() -and !$_.TrimStart().StartsWith('#')) {
            $entry = $_ -split '=', 2
            if ($entry.Length -ne 2) { throw "Invalid settings format in $Path" }
            $settings[$entry[0].Trim()] = $entry[1]
        }
    }
    return $settings
}

function Import-ProjectEnvironment([switch]$TestDatabase) {
    $toolSettings = Read-ProjectEnv (Join-Path $script:LocalDir 'tools.env')
    foreach ($key in @('JAVA_HOME', 'MAVEN_HOME')) {
        if (!$toolSettings.ContainsKey($key)) { throw "Missing $key in .local/tools.env" }
        [Environment]::SetEnvironmentVariable($key, $toolSettings[$key], 'Process')
    }
    if (!(Test-Path -LiteralPath (Join-Path $env:JAVA_HOME 'bin\java.exe'))) { throw 'Configured local Java is missing.' }
    if (!(Test-Path -LiteralPath (Join-Path $env:MAVEN_HOME 'bin\mvn.cmd'))) { throw 'Configured local Maven is missing.' }
    $dbFile = if ($TestDatabase) { 'oracle-test.env' } else { 'oracle.env' }
    $dbSettings = Read-ProjectEnv (Join-Path $script:LocalDir $dbFile)
    foreach ($key in @('DB_URL', 'DB_USERNAME', 'DB_PASSWORD')) {
        if (!$dbSettings.ContainsKey($key) -or !$dbSettings[$key]) { throw "Missing $key in .local/$dbFile" }
        [Environment]::SetEnvironmentVariable($key, $dbSettings[$key], 'Process')
    }
    $env:Path = (Join-Path $env:JAVA_HOME 'bin') + ';' + $env:Path
}

function Get-ManagedServer {
    if (!(Test-Path -LiteralPath $script:ServerStatePath)) { return $null }
    $state = Get-Content -LiteralPath $script:ServerStatePath -Encoding UTF8 -Raw | ConvertFrom-Json
    if ($state.jarPath -ne $script:JarPath -or $state.javaPath -ne (Join-Path $env:JAVA_HOME 'bin\java.exe')) { throw 'Saved server record does not belong to this project. Review .local/server.json.' }
    $serverProcess = Get-CimInstance Win32_Process -Filter "ProcessId=$([int]$state.pid)" -ErrorAction SilentlyContinue
    if (!$serverProcess) { return $null }
    $expectedJarArgument = '"' + $script:JarPath + '"'
    $expectedStarted = [DateTime]::Parse($state.startedAt).ToUniversalTime()
    $actualStarted = $serverProcess.CreationDate.ToUniversalTime()
    if ($serverProcess.ExecutablePath -ne $state.javaPath -or !$serverProcess.CommandLine.Contains($expectedJarArgument) -or [Math]::Abs(($actualStarted - $expectedStarted).TotalSeconds) -gt 3) {
        throw 'Saved process ID is used by a different process; it will not be stopped.'
    }
    return $state
}

function Test-ServerReady([int]$Port) {
    try {
        $response = Invoke-WebRequest -Uri "http://127.0.0.1:$Port/api/dashboard" -TimeoutSec 3 -UseBasicParsing
        return $response.StatusCode -eq 200
    } catch { return $false }
}
