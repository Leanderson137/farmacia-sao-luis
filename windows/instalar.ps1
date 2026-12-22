# Cria (ou remove, com -Remover) os atalhos do sistema da Farmácia São Luís neste computador:
#   - "Farmácia São Luís" na área de trabalho e no menu Iniciar: abre o sistema numa janela própria;
#   - na pasta Inicializar do Windows: liga o sistema em segundo plano, sem janela, quando o computador liga.
# Usado pelo instalar-no-computador.bat e pelo remover-do-computador.bat (os dois nesta pasta).
param([switch]$Remover)
$ErrorActionPreference = 'Stop'

$pasta = Split-Path -Parent $MyInvocation.MyCommand.Path
$raiz = Split-Path -Parent $pasta
$wscript = Join-Path $env:SystemRoot 'System32\wscript.exe'
# Ícone dos atalhos: a arte da farmácia (icone-fsl.ico). O logo FSL (farmacia-sao-luis.ico) fica na tela de abertura.
# Ao trocar a imagem, use um nome de arquivo novo: o Windows guarda o ícone pelo nome e não percebe a troca.
$icone = Join-Path $pasta 'icone-fsl.ico'
$shell = New-Object -ComObject WScript.Shell

$atalhos = @(
    @{ Arquivo = Join-Path ([Environment]::GetFolderPath('Desktop')) 'Farmácia São Luís.lnk'
       Script = 'abrir.vbs'; Descricao = 'Abre o sistema da Farmácia São Luís' },
    @{ Arquivo = Join-Path ([Environment]::GetFolderPath('Programs')) 'Farmácia São Luís.lnk'
       Script = 'abrir.vbs'; Descricao = 'Abre o sistema da Farmácia São Luís' },
    @{ Arquivo = Join-Path ([Environment]::GetFolderPath('Startup')) 'Farmácia São Luís (ligar com o Windows).lnk'
       Script = 'ligar-em-segundo-plano.vbs'; Descricao = 'Liga o sistema da Farmácia São Luís em segundo plano' }
)

# Atalho da versão anterior, que abria a janela preta do iniciar.bat ao ligar o computador.
$antigo = Join-Path ([Environment]::GetFolderPath('Startup')) 'Farmacia Sao Luis.lnk'
if (Test-Path -LiteralPath $antigo) { Remove-Item -LiteralPath $antigo }

if ($Remover) {
    foreach ($a in $atalhos) {
        if (Test-Path -LiteralPath $a.Arquivo) { Remove-Item -LiteralPath $a.Arquivo }
    }
    Write-Host ''
    Write-Host 'Pronto: os atalhos foram removidos. O sistema não liga mais sozinho com o Windows.'
    Write-Host 'Os dados e a pasta do sistema continuam como estavam.'
    return
}

foreach ($a in $atalhos) {
    $atalho = $shell.CreateShortcut($a.Arquivo)
    $atalho.TargetPath = $wscript
    $atalho.Arguments = '"' + (Join-Path $pasta $a.Script) + '"'
    $atalho.WorkingDirectory = $raiz
    $atalho.IconLocation = "$icone,0"
    $atalho.Description = $a.Descricao
    $atalho.Save()
}

# Pede ao Windows para redesenhar os ícones (senão ele pode continuar mostrando a imagem antiga).
try { Start-Process -FilePath (Join-Path $env:SystemRoot 'System32\ie4uinit.exe') -ArgumentList '-show' -Wait -ErrorAction Stop } catch { }

Write-Host ''
Write-Host 'Pronto! Foram criados:'
Write-Host '  - o ícone "Farmácia São Luís" na área de trabalho e no menu Iniciar (abre o sistema numa janela própria);'
Write-Host '  - a abertura automática: quando o computador ligar, o sistema já liga sozinho, sem janela.'
Write-Host ''
Write-Host 'Para desligar o sistema: windows\desligar-sistema.bat. Para tirar os atalhos: windows\remover-do-computador.bat.'
