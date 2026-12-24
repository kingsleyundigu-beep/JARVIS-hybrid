@echo off
setlocal
cd /d "%~dp0.."
where py >nul 2>nul
if %errorlevel%==0 (
  py -3 desktop\jarvis_desktop.py
) else (
  python desktop\jarvis_desktop.py
)
if errorlevel 1 (
  echo.
  echo J.A.R.V.I.S. could not start. Install Python 3.11 or newer and ensure it is on PATH.
  pause
)
endlocal
