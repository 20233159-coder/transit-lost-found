param(
    [Alias('Test')][switch]$TestDatabase,
    [Parameter(ValueFromRemainingArguments = $true)][string[]]$MavenArgs = @('verify')
)
. (Join-Path $PSScriptRoot 'common.ps1')
Import-ProjectEnvironment -TestDatabase:$TestDatabase
Push-Location -LiteralPath $script:ProjectRoot
try {
    & (Join-Path $env:MAVEN_HOME 'bin\mvn.cmd') @MavenArgs
    $resultCode = $LASTEXITCODE
} finally { Pop-Location }
if ($resultCode -ne 0) { throw "Maven failed with exit code $resultCode." }
