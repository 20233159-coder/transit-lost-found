. (Join-Path $PSScriptRoot 'common.ps1')
& (Join-Path $PSScriptRoot 'test.ps1')
& (Join-Path $PSScriptRoot 'maven.ps1') '-DskipTests' 'package'
$outputDir = Join-Path $script:ProjectRoot 'deliverables'
New-Item -ItemType Directory -Path $outputDir -Force | Out-Null
Copy-Item -LiteralPath $script:JarPath -Destination (Join-Path $outputDir 'transit-lost-found-1.0.0.jar') -Force
$excluded = @('.local', '.tools', '.git', 'target', 'deliverables', 'node_modules')
$included = Get-ChildItem -LiteralPath $script:ProjectRoot -Force | Where-Object { $_.Name -notin $excluded } | ForEach-Object { $_.FullName }
Compress-Archive -LiteralPath $included -DestinationPath (Join-Path $outputDir 'transit-lost-found-source.zip') -Force
Write-Output 'Application JAR and source ZIP created in deliverables. Local credentials and downloaded tools are excluded.'
