@echo off
chcp 65001 >nul
echo Компьютерийн үзүүлэлт
powershell.exe -NoProfile -Command "Get-CimInstance Win32_Processor | Select-Object Name,LoadPercentage; Get-CimInstance Win32_OperatingSystem | Select-Object TotalVisibleMemorySize,FreePhysicalMemory | Format-List; Get-CimInstance Win32_VideoController | Select-Object Name | Format-List; Get-PSDrive -PSProvider FileSystem | Format-Table Name,Free; Get-Process | Sort-Object WorkingSet64 -Descending | Select-Object -First 6 Name,WorkingSet64 | Format-Table; Get-NetTCPConnection -State Listen | Where-Object LocalPort -in 11434,8743 | Format-Table LocalAddress,LocalPort"
for %%X in (java javac python py node npm git adb ollama) do where %%X
if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" devices
pause
