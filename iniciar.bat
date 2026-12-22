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
where node >nul 2>nul
if errorlevel 1 (
  echo O Node.js nao esta instalado. Baixe a versao LTS em nodejs.org, instale e abra este arquivo de novo.
  pause
  exit /b 1
)
rem Instala ou atualiza as bibliotecas (rapido quando ja esta tudo em dia).
call npm install --no-audit --no-fund --loglevel=error
call npm --prefix frontend install --no-audit --no-fund --loglevel=error
echo.
echo Ligando o sistema da Farmacia Sao Luis. O navegador abre sozinho quando estiver pronto.
echo Depois de uma atualizacao o sistema e gerado de novo, e isso pode levar alguns minutos.
echo Para desligar, feche esta janela.
echo.
call npm run loja
pause
