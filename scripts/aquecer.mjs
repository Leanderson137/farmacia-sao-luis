// No "npm run dev", o Next.js só compila cada tela na primeira vez que ela é aberta.
// Este script espera a API e as telas subirem, abre cada rota uma vez (para o primeiro clique já ser rápido)
// e, no fim, abre o navegador na tela de vendas. Termina sozinho; se algo falhar, só avisa (nunca derruba o sistema).
// Para não abrir o navegador, defina SEM_NAVEGADOR=1.
import { spawn } from 'node:child_process'

const telas = 'http://127.0.0.1:5174'
const api = 'http://127.0.0.1:5000/api/categories'
const rotas = ['/vendas/', '/historico-vendas/', '/estoque/', '/compras/', '/financeiro/', '/relatorios/', '/controlados/', '/configuracoes/']
const esperar = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

const respondendo = async (url) => {
  try {
    return (await fetch(url, { signal: AbortSignal.timeout(10000) })).ok
  } catch {
    return false
  }
}

/** Espera até 4 minutos (na primeira vez o Maven e o Next.js demoram mais). */
const aguardar = async (url) => {
  for (let tentativa = 0; tentativa < 240; tentativa++) {
    if (await respondendo(url)) return true
    await esperar(1000)
  }
  return false
}

const abrirNavegador = (endereco) => {
  if (process.env.SEM_NAVEGADOR) return
  const [comando, args] = process.platform === 'win32' ? ['cmd', ['/c', 'start', '', endereco]]
    : process.platform === 'darwin' ? ['open', [endereco]] : ['xdg-open', [endereco]]
  spawn(comando, args, { detached: true, stdio: 'ignore' }).on('error', () => undefined).unref()
}

try {
  if (await aguardar(telas + rotas[0])) {
    const inicio = Date.now()
    for (const rota of rotas.slice(1)) await fetch(telas + rota).catch(() => undefined)
    const apiPronta = await aguardar(api)
    console.log(`Telas preparadas em ${((Date.now() - inicio) / 1000).toFixed(1)} s.${apiPronta ? '' : ' A API ainda não respondeu.'} Abrindo ${telas}/vendas/`)
    abrirNavegador(`${telas}/vendas/`)
  }
} catch {
  // aquecer é só uma ajuda: em caso de erro, as telas compilam no primeiro clique, como antes
}
