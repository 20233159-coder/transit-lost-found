$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$toolsDir = Join-Path $projectRoot '.tools'
$localDir = Join-Path $projectRoot '.local'
New-Item -ItemType Directory -Path $toolsDir, $localDir -Force | Out-Null

$jdkDir = Get-ChildItem -LiteralPath $toolsDir -Directory | Where-Object { $_.Name -like 'jdk-21*' -and (Test-Path -LiteralPath (Join-Path $_.FullName 'bin\javac.exe')) } | Select-Object -First 1
if (!$jdkDir) {
    Write-Output 'Downloading Eclipse Temurin JDK 21 from the official Adoptium API...'
    $metadata = Invoke-RestMethod -Uri 'https://api.adoptium.net/v3/assets/latest/21/hotspot?architecture=x64&image_type=jdk&os=windows&vendor=eclipse'
    $asset = $metadata[0]
    $archivePath = Join-Path $toolsDir 'temurin-jdk21.zip'
    Invoke-WebRequest -Uri $asset.binary.package.link -OutFile $archivePath
    if ((Get-FileHash -LiteralPath $archivePath -Algorithm SHA256).Hash.ToLowerInvariant() -ne $asset.binary.package.checksum.ToLowerInvariant()) { throw 'JDK SHA-256 verification failed.' }
    Expand-Archive -LiteralPath $archivePath -DestinationPath $toolsDir -Force
    $jdkDir = Get-ChildItem -LiteralPath $toolsDir -Directory | Where-Object { $_.Name -like 'jdk-21*' -and (Test-Path -LiteralPath (Join-Path $_.FullName 'bin\javac.exe')) } | Select-Object -First 1
    @{ version = $asset.version.openjdk_version; source = $asset.binary.package.link; sha256 = $asset.binary.package.checksum; home = $jdkDir.FullName } | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $toolsDir 'jdk-source.json') -Encoding UTF8
}

$mavenDir = Join-Path $toolsDir 'apache-maven-3.9.11'
if (!(Test-Path -LiteralPath (Join-Path $mavenDir 'bin\mvn.cmd'))) {
    Write-Output 'Downloading Apache Maven 3.9.11 from the official Apache archive...'
    $sourceUrl = 'https://archive.apache.org/dist/maven/maven-3/3.9.11/binaries/apache-maven-3.9.11-bin.zip'
    $archivePath = Join-Path $toolsDir 'apache-maven-3.9.11-bin.zip'
    Invoke-WebRequest -Uri $sourceUrl -OutFile $archivePath
    $checksum = (((Invoke-WebRequest -Uri ($sourceUrl + '.sha512')).Content.Trim()) -split '\s+')[0]
    if ((Get-FileHash -LiteralPath $archivePath -Algorithm SHA512).Hash.ToLowerInvariant() -ne $checksum.ToLowerInvariant()) { throw 'Maven SHA-512 verification failed.' }
    Expand-Archive -LiteralPath $archivePath -DestinationPath $toolsDir -Force
    @{ version = '3.9.11'; source = $sourceUrl; sha512 = $checksum; home = $mavenDir } | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $toolsDir 'maven-source.json') -Encoding UTF8
}

$settings = "JAVA_HOME=$($jdkDir.FullName)`nMAVEN_HOME=$mavenDir`n"
[System.IO.File]::WriteAllText((Join-Path $localDir 'tools.env'), $settings, [System.Text.UTF8Encoding]::new($false))
$env:JAVA_HOME = $jdkDir.FullName
& (Join-Path $mavenDir 'bin\mvn.cmd') --version
if ($LASTEXITCODE -ne 0) { throw 'Maven installation verification failed.' }
Write-Output 'Local tools are ready; settings saved to .local/tools.env.'
