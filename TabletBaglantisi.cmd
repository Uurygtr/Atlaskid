@echo off
cd /d "%~dp0"
python -m parent_console.lan_bridge
if errorlevel 1 pause
