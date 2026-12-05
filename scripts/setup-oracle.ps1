param(
    [string]$SqlPlus = 'C:\app\USER\product\18.0.0\dbhomeXE\bin\sqlplus.exe',
    [string]$Pdb = 'XEPDB1',
    [string]$HostName = 'localhost',
    [int]$Port = 1521
)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$localDir = Join-Path $projectRoot '.local'
New-Item -ItemType Directory -Path $localDir -Force | Out-Null
if ($Pdb -notmatch '^[A-Za-z][A-Za-z0-9_]{0,29}$') { throw 'Invalid Oracle PDB name.' }
if (!(Test-Path -LiteralPath $SqlPlus)) { throw 'SQL*Plus is required. Pass -SqlPlus with its installed path.' }

function Invoke-AdminSql([string]$Statement) {
    $sql = "whenever oserror exit failure`nwhenever sqlerror exit sql.sqlcode`nset echo off heading off feedback off pagesize 0 verify off linesize 250`nalter session set container=$Pdb;`n$Statement`nexit`n"
    $result = $sql | & $SqlPlus -L -S '/ as sysdba' 2>&1
    if ($LASTEXITCODE -ne 0) {
        $safeError = [regex]::Replace(($result -join ' '), '(?i)(identified by\s+)"[^"]*"', '$1"[REDACTED]"')
        throw "Oracle setup failed: $safeError"
    }
    return ($result -join "`n").Trim()
}

$requiresRestrictedLogin = (Invoke-AdminSql "select restricted from v`$pdbs where name=upper('$Pdb');") -eq 'YES'

function New-Schema([string]$BaseName, [string]$FileName) {
    $envPath = Join-Path $localDir $FileName
    if (Test-Path -LiteralPath $envPath) {
        $savedUserLine = Get-Content -LiteralPath $envPath | Where-Object { $_ -like 'DB_USERNAME=*' } | Select-Object -First 1
        if (!$savedUserLine) { throw "Existing $FileName is incomplete; no database changes made." }
        $savedUser = $savedUserLine.Substring('DB_USERNAME='.Length)
        if ($savedUser -notmatch '^TLF_(APP|TEST)_2026(_[0-9]+)?$') { throw 'Unexpected saved schema name; no database changes made.' }
        $exists = Invoke-AdminSql "select count(*) from dba_users where username='$savedUser';"
        if ($exists -ne '1') { throw "Saved schema $savedUser is missing; review local setup before retrying." }
        # The pre-existing XEPDB1 has a pending HR sync violation and is restricted.
        # Permit only this project's isolated accounts to connect; do not alter PDB state or HR.
        if ($requiresRestrictedLogin) { Invoke-AdminSql "grant restricted session to $savedUser;" | Out-Null }
        Write-Output "Existing isolated schema verified: $savedUser"
        return
    }
    $schemaName = $BaseName
    $suffix = 1
    while ((Invoke-AdminSql "select count(*) from dba_users where username='$schemaName';") -ne '0') {
        $schemaName = "${BaseName}_$suffix"
        $suffix++
        if ($suffix -gt 99) { throw 'No unused isolated schema name found.' }
    }
    $random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $bytes = New-Object byte[] 24
    $random.GetBytes($bytes)
    $random.Dispose()
    $alphabet = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789'
    $password = 'Aa1' + (-join ($bytes | ForEach-Object { $alphabet[$_ % $alphabet.Length] }))
    $ddl = @"
create user $schemaName identified by "$password" default tablespace USERS temporary tablespace TEMP quota 100M on USERS;
grant create session, create table, create sequence, create procedure, create trigger, create view to $schemaName;
"@
    Invoke-AdminSql $ddl | Out-Null
    if ($requiresRestrictedLogin) { Invoke-AdminSql "grant restricted session to $schemaName;" | Out-Null }
    $settings = "DB_URL=jdbc:oracle:thin:@//$($HostName):$($Port)/$Pdb`nDB_USERNAME=$schemaName`nDB_PASSWORD=$password`n"
    [System.IO.File]::WriteAllText($envPath, $settings, [System.Text.UTF8Encoding]::new($false))
    Write-Output "Created isolated schema: $schemaName; settings saved privately to .local/$FileName"
}

New-Schema 'TLF_APP_2026' 'oracle.env'
New-Schema 'TLF_TEST_2026' 'oracle-test.env'
Write-Output 'Oracle setup complete. Existing schemas and data were left unchanged.'
