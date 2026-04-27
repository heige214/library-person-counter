@echo off
title Library Person Counter - Launcher

echo ============================================
echo   Library Person Counter - One-Click Launch
echo ============================================
echo.

:: ========== 1. Python Detection Service ==========
echo [1/3] Starting Python detection service (port 5000)...
start "Python Service" cmd /c "pushd "%~dp0python_service" && python main.py"
timeout /t 4 /nobreak >nul

:: ========== 2. Java Backend ==========
echo [2/3] Starting Java backend (port 8081)...
start "Java Backend" cmd /c "pushd "%~dp0java_service" && mvn spring-boot:run"
timeout /t 10 /nobreak >nul

:: ========== 3. Vue Frontend ==========
echo [3/3] Starting Vue frontend (port 5173)...
start "Vue Frontend" cmd /c "pushd "%~dp0vue_frontend" && npm run dev"

echo.
echo ============================================
echo   All services started!
echo.
echo   Python Service  http://localhost:5000
echo   Java Backend    http://localhost:8081
echo   Vue Frontend    http://localhost:5173
echo.
echo   Close a window to stop the service
echo ============================================
echo.
pause
