// Roda antes do "npm run dev" (predev): se o sistema do ícone estiver ligado em segundo plano, desliga para liberar
// a porta da API (5000), que o modo de desenvolvimento também usa. Se a porta estiver com outro programa, só avisa.
import { execSync } from 'node:child_process'
import { existsSync, readFileSync } from 'node:fs'
import path from 'node:path'

const raiz = path.resolve(import.meta.dirname, '..')
const arquivoEnv = path.join(raiz, 'backend', '.env')
const porta = (existsSync(arquivoEnv) && /^\s*PORT\s*=\s*"?(\d+)/m.exec(readFileSync(arquivoEnv, 'utf8'))?.[1]) || '5000'
const windows = process.platform === 'win32'

/** 'livre', 'nosso' (o sistema da farmácia responde) ou 'outro'. */
const situacao = async () => {
  try {
    const resposta = await fetch(`http://127.0.0.1:${porta}/api/docs`, { signal: AbortSignal.timeout(4000) })
    const texto = await resposta.text()
    return texto.includes('Farmácia São Luís') ? 'nosso' : 'outro'
  } catch (erro) {
    // aceitou a conexão mas não respondeu: costuma ser o sistema travado
    return erro?.name === 'TimeoutError' ? 'nosso' : 'livre'
  }
}

/** Programas (pid e nome) escutando na porta. */
const donosDaPorta = () => {
  try {
    if (windows) {
      const saida = execSync(`powershell -NoProfile -Command "Get-NetTCPConnection -LocalPort ${porta} -State Listen -ErrorAction SilentlyContinue | ForEach-Object { $p = Get-Process -Id $_.OwningProcess; '{0} {1}' -f $p.Id, $p.ProcessName }"`, { encoding: 'utf8' })
      return saida.split(/\r?\n/).filter(Boolean).map((linha) => { const [pid, nome] = linha.trim().split(' '); return { pid: Number(pid), nome } })
    }
    return execSync(`lsof -ti tcp:${porta} -sTCP:LISTEN`, { encoding: 'utf8' }).split(/\s+/).filter(Boolean)
      .map((pid) => ({ pid: Number(pid), nome: execSync(`ps -o comm= -p ${pid}`, { encoding: 'utf8' }).trim() }))
  } catch {
    return []
  }
}

const estado = await situacao()
if (estado === 'outro') {
  console.log(`Atenção: a porta ${porta} está sendo usada por outro programa. A API do npm run dev não vai conseguir ligar.`)
} else if (estado === 'nosso') {
  const java = donosDaPorta().filter((dono) => /java/i.test(dono.nome))
  for (const { pid } of java) {
    try { process.kill(pid) } catch { /* já tinha saído */ }
  }
  if (java.length) {
    console.log('O sistema do ícone estava ligado em segundo plano: desliguei para o npm run dev usar a porta.')
    console.log('Quando terminar de mexer, é só clicar no ícone de novo.')
    await new Promise((pronto) => setTimeout(pronto, 1500))
  }
}
