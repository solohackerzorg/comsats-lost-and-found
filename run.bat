@echo off
rem Compile and run the COMSATS Lost and Found Management System (Java).
cd /d %~dp0

where javac >nul 2>nul
if errorlevel 1 (
  echo JDK 17 or newer is required. Install it, then run this file again.
  pause
  exit /b 1
)

if not exist out mkdir out
dir /s /b src\main\*.java > %TEMP%\comsats-lost-and-found-sources.txt
javac -d out @%TEMP%\comsats-lost-and-found-sources.txt
if errorlevel 1 pause & exit /b 1
java -cp "out;src\main\resources" com.comsats.lostandfound.Main %*
