// No "npm run dev", o Next.js só compila cada tela na primeira vez que ela é aberta.
// Este script espera as telas subirem e abre cada rota uma vez, para que o primeiro clique já seja rápido.
// Termina sozinho; se algo falhar, só avisa (nunca derruba o sistema).
const base = 'http://127.0.0.1:5174'
const rotas = ['/vendas/', '/historico-vendas/', '/estoque/', '/compras/', '/financeiro/', '/relatorios/', '/controlados/', '/configuracoes/']
const esperar = (ms) => new Promise((resolve) => setTimeout(resolve, ms))

const pronto = async () => {
  for (let tentativa = 0; tentativa < 180; tentativa++) {
    try {
      if ((await fetch(base + rotas[0])).ok) return true
    } catch { /* ainda subindo */ }
    await esperar(1000)
  }
  return false
}

try {
  if (await pronto()) {
    const inicio = Date.now()
    for (const rota of rotas.slice(1)) await fetch(base + rota).catch(() => undefined)
    console.log(`Telas preparadas em ${((Date.now() - inicio) / 1000).toFixed(1)} s. Abra http://127.0.0.1:5174`)
  }
} catch {
  // aquecer é só uma ajuda: em caso de erro, as telas compilam no primeiro clique, como antes
}
