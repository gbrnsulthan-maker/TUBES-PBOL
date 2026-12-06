@echo off
setlocal
title SportField Booking
cd /d "%~dp0"

where mvn >nul 2>nul
if errorlevel 1 (
  echo Apache Maven tidak ditemukan di PATH.
  pause
  exit /b 1
)

echo [1/3] Mengompilasi project dengan Maven...
call mvn -q clean package
if errorlevel 1 (
  echo.
  echo Kompilasi gagal. Periksa pesan error di atas.
  pause
  exit /b 1
)

echo [2/3] Menyiapkan dependency runtime...
call mvn -q dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target\dependency
if errorlevel 1 (
  echo Gagal menyiapkan dependency.
  pause
  exit /b 1
)

echo [3/3] Menjalankan SportField Booking...
java -cp "target\classes;target\dependency\*" com.sportfield.Main
if errorlevel 1 pause
endlocal
