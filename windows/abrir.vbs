' Abre o sistema da Farmacia Sao Luis numa janela propria, como um aplicativo (atalho da area de trabalho).
' Se o sistema ainda nao estiver ligado, liga em segundo plano; a janela mostra "Abrindo o sistema..." ate ficar pronto.
Option Explicit
Dim fso, shell, pasta, raiz, porta, pagina, navegador
Set fso = CreateObject("Scripting.FileSystemObject")
Set shell = CreateObject("WScript.Shell")
pasta = fso.GetParentFolderName(WScript.ScriptFullName)
raiz = fso.GetParentFolderName(pasta)
porta = LerPorta(raiz & "\backend\.env")

LigarEmSegundoPlano

pagina = "file:///" & Replace(Replace(pasta, "\", "/"), " ", "%20") & "/carregando.html?porta=" & porta
navegador = AcharNavegador()
If navegador <> "" Then
  ' --app: janela sem barra de endereco nem abas
  shell.Run """" & navegador & """ --app=""" & pagina & """ --start-maximized", 1, False
Else
  shell.Run """" & pasta & "\carregando.html""", 1, False
End If

Function AcharNavegador()
  Dim candidatos, caminho
  candidatos = Array( _
    shell.ExpandEnvironmentStrings("%ProgramFiles(x86)%") & "\Microsoft\Edge\Application\msedge.exe", _
    shell.ExpandEnvironmentStrings("%ProgramFiles%") & "\Microsoft\Edge\Application\msedge.exe", _
    shell.ExpandEnvironmentStrings("%ProgramFiles%") & "\Google\Chrome\Application\chrome.exe", _
    shell.ExpandEnvironmentStrings("%LocalAppData%") & "\Google\Chrome\Application\chrome.exe")
  AcharNavegador = ""
  For Each caminho In candidatos
    If fso.FileExists(caminho) Then
      AcharNavegador = caminho
      Exit Function
    End If
  Next
End Function

' ---- partes usadas pelos dois arquivos .vbs ----
Function LerPorta(arquivo)
  LerPorta = "5000"
  If Not fso.FileExists(arquivo) Then Exit Function
  Dim texto, linha
  Set texto = fso.OpenTextFile(arquivo, 1)
  Do While Not texto.AtEndOfStream
    linha = Trim(texto.ReadLine)
    If Left(linha, 5) = "PORT=" Then LerPorta = Replace(Trim(Mid(linha, 6)), """", "")
  Loop
  texto.Close
End Function

Sub LigarEmSegundoPlano()
  ' Sem janela. Se o sistema ja estiver ligado (ou ligando), o loja.mjs nao faz nada.
  shell.CurrentDirectory = raiz
  shell.Run "node scripts\loja.mjs --em-segundo-plano", 0, False
End Sub
