@echo off
rem Cria o icone "Farmacia Sao Luis" na area de trabalho e faz o sistema ligar sozinho com o Windows.
rem Basta rodar uma vez em cada computador (rodar de novo so atualiza os atalhos).
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0instalar.ps1"
echo.
pause
