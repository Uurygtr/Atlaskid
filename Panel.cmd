@echo off
cd /d "%~dp0"
python -m parent_console.gui
if errorlevel 1 pause
