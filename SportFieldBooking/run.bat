@echo off
title SportField Booking
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1" -Run
if errorlevel 1 (
    pause
    exit /b 1
)
