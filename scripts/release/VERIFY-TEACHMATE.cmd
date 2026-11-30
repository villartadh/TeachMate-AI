@echo off
setlocal
cd /d "%~dp0"
where node >nul 2>&1
if errorlevel 1 (
  echo Node.js 22 LTS is required. Install it before verifying TeachMate.
  pause
  exit /b 1
)
node start.cjs --verify
set "result=%errorlevel%"
pause
exit /b %result%
