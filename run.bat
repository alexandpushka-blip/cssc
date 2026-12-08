@echo off
setlocal
set "NICKNAME=Player"
set "TEMPLAR_NICKNAME=%NICKNAME%"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0launcher.ps1"
set "RC=%ERRORLEVEL%"
if not "%RC%"=="0" (
  echo.
  echo Launch failed. Exit code: %RC%
  pause
)
exit /b %RC%
