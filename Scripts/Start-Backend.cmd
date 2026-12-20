@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0..\Source-Code\Backend"
set PYTHONUTF8=1
if not exist ".venv\Scripts\python.exe" (
  py -3 -m venv .venv
  if errorlevel 1 python -m venv .venv
)
if not exist ".venv\Scripts\python.exe" goto fail
".venv\Scripts\python.exe" -c "import cryptography" 2>nul
if errorlevel 1 ".venv\Scripts\python.exe" -m pip install -r requirements.txt
if errorlevel 1 goto fail
".venv\Scripts\python.exe" server.py
if errorlevel 1 goto fail
exit /b 0
:fail
echo Сервер ассангүй. Python, сүлжээ болон портын тохиргоог шалгана уу.
pause
