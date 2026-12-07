@echo off
title SportField Booking (Mode Demo)
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1"
if errorlevel 1 (
    pause
    exit /b 1
)
java --enable-native-access=ALL-UNNAMED -Dsportfield.dataDir="%~dp0data-demo" -Dsportfield.demo=true -cp "build\classes;libs\flatlaf-3.4.jar;libs\mysql-connector-j-9.5.0.jar" com.sportfield.Main
if errorlevel 1 (
    pause
    exit /b 1
)
