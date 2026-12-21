@echo off
chcp 65001 >nul
cd /d "%~dp0"
title Farmacia Sao Luis
where java >nul 2>nul
if errorlevel 1 (
  echo O Java 21 nao esta instalado. Baixe o Temurin 21 JDK em adoptium.net, instale e abra este arquivo de novo.
  pause
  exit /b 1
)
if not exist "node_modules\concurrently" call npm install
if not exist "frontend\node_modules\next" call npm --prefix frontend install
echo.
echo Ligando o sistema: API em http://127.0.0.1:5000 e telas em http://127.0.0.1:5174
echo Na primeira vez o backend baixa as bibliotecas e pode levar alguns minutos.
echo Para desligar, feche esta janela.
echo.
call npm run dev
pause
