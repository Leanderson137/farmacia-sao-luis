@echo off
rem Desliga o sistema que esta rodando em segundo plano (por exemplo, antes de usar o npm run dev).
powershell -NoProfile -ExecutionPolicy Bypass -Command "$porta = 5000; $env_arquivo = Join-Path '%~dp0..' 'backend\.env'; if (Test-Path $env_arquivo) { $linha = Select-String -Path $env_arquivo -Pattern '^PORT=(\d+)' | Select-Object -First 1; if ($linha) { $porta = [int]$linha.Matches[0].Groups[1].Value } }; $conexoes = Get-NetTCPConnection -LocalPort $porta -State Listen -ErrorAction SilentlyContinue; if ($conexoes) { $conexoes | ForEach-Object { Stop-Process -Id $_.OwningProcess -Force }; Write-Host 'Sistema desligado.' } else { Write-Host 'O sistema nao estava ligado.' }"
echo.
pause
