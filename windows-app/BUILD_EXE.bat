@echo off
setlocal
cd /d "%~dp0"
title Build PV String TC (Windows)
echo ============================================
echo  PV String T&C - build Windows .exe
echo ============================================
where node >nul 2>nul
if errorlevel 1 (
  echo Node.js belum dipasang. Pasang dari https://nodejs.org kemudian jalankan fail ini semula.
  pause & exit /b 1
)
rem Kalau abang letak PV_String_TC_Windows.html versi baru dalam folder ini, ia dipakai sebagai app.
if exist "PV_String_TC_Windows.html" (
  copy /Y "PV_String_TC_Windows.html" "index.html" >nul
  echo Guna PV_String_TC_Windows.html sebagai app.
)
if not exist node_modules (
  echo Memasang Electron, sila tunggu...
  call npm.cmd install
  if errorlevel 1 ( echo npm install gagal. & pause & exit /b 1 )
)
echo Membina .exe, sila tunggu...
call npm.cmd run build
if errorlevel 1 ( echo Build gagal. Tangkap skrin ralat dan hantar kepada Elena. & pause & exit /b 1 )
echo.
echo SIAP. Fail .exe ada dalam folder dist.
start "" "%~dp0dist"
pause
