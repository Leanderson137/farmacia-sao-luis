@echo off
rem Remove os atalhos do sistema (area de trabalho, menu Iniciar e abertura automatica com o Windows).
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0instalar.ps1" -Remover
echo.
pause
