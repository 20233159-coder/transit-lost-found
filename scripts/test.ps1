. (Join-Path $PSScriptRoot 'common.ps1')
$appSettings = Read-ProjectEnv (Join-Path $script:LocalDir 'oracle.env')
$testSettings = Read-ProjectEnv (Join-Path $script:LocalDir 'oracle-test.env')
if ($appSettings['DB_USERNAME'] -eq $testSettings['DB_USERNAME'] -and $appSettings['DB_URL'] -eq $testSettings['DB_URL']) { throw 'Tests must use a dedicated Oracle schema.' }
& (Join-Path $PSScriptRoot 'maven.ps1') -TestDatabase 'verify'
Write-Output 'Oracle integration tests passed; reports are in target/surefire-reports.'
