' Liga o sistema da Farmacia Sao Luis em segundo plano, sem janela (atalho da pasta Inicializar do Windows).
' Depois e so clicar no icone da area de trabalho para abrir.
Option Explicit
Dim fso, shell, pasta, raiz
Set fso = CreateObject("Scripting.FileSystemObject")
Set shell = CreateObject("WScript.Shell")
pasta = fso.GetParentFolderName(WScript.ScriptFullName)
raiz = fso.GetParentFolderName(pasta)

LigarEmSegundoPlano

Sub LigarEmSegundoPlano()
  ' Sem janela. Se o sistema ja estiver ligado (ou ligando), o loja.mjs nao faz nada.
  shell.CurrentDirectory = raiz
  shell.Run "node scripts\loja.mjs --em-segundo-plano", 0, False
End Sub
