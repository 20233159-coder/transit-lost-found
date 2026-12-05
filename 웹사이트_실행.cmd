@echo off
chcp 65001 >nul
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start.ps1" -Port 8088
if errorlevel 1 (
  echo 서버 실행 결과를 확인해 주세요.
  pause
  exit /b 1
)
start "" "http://127.0.0.1:8088"
