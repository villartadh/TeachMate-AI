@echo off
setlocal
cd /d "%~dp0"
where node >nul 2>&1
if errorlevel 1 (
  echo Node.js 22 LTS is required. Install it before starting TeachMate.
  pause
  exit /b 1
)
node start.cjs
set "result=%errorlevel%"
if not "%result%"=="0" pause
exit /b %result%
