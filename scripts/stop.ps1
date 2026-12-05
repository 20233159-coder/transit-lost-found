. (Join-Path $PSScriptRoot 'common.ps1')
Import-ProjectEnvironment
$running = Get-ManagedServer
if (!$running) { Write-Output 'The project server is already stopped.'; return }
Stop-Process -Id ([int]$running.pid) -ErrorAction Stop
Wait-Process -Id ([int]$running.pid) -Timeout 15 -ErrorAction SilentlyContinue
Remove-Item -LiteralPath $script:ServerStatePath -Force
Write-Output 'The project server stopped.'
