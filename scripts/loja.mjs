// Liga o sistema para o dia a dia na farmácia (npm run loja, ou dois cliques no iniciar.bat):
//   1. instala as bibliotecas e gera de novo só o que mudou desde a última vez (telas em frontend/out, backend em backend/target);
//   2. liga o backend, que serve as telas e a API no mesmo endereço (http://127.0.0.1:5000);
//   3. abre o navegador quando o sistema estiver pronto.
// Opções:
//   --sem-navegador      não abre o navegador
//   --em-segundo-plano   para o ícone da área de trabalho e o início com o Windows: sem janela e sem navegador; o que
//                        aconteceu ao ligar fica em backend/logs/ao-ligar.log (o resto, nos logs do dia)
// Se o sistema já estiver ligado (ou ligando), não liga de novo.
// Para mexer no código use "npm run dev", que mostra as mudanças na hora.
import { spawn, spawnSync } from 'node:child_process'
import { closeSync, existsSync, mkdirSync, openSync, readdirSync, readFileSync, rmSync, statSync, writeFileSync, writeSync } from 'node:fs'
import path from 'node:path'

const raiz = path.resolve(import.meta.dirname, '..')
const frontend = path.join(raiz, 'frontend')
const backend = path.join(raiz, 'backend')
const windows = process.platform === 'win32'
const segundoPlano = process.argv.includes('--em-segundo-plano')
const abrirNavegador = !segundoPlano && !process.argv.includes('--sem-navegador')

// Em segundo plano não há tela: as mensagens e a saída das gerações vão para backend/logs/ao-ligar.log.
const pastaDeLogs = path.join(backend, 'logs')
mkdirSync(pastaDeLogs, { recursive: true })
const arquivoDeRegistro = path.join(pastaDeLogs, 'ao-ligar.log')
const registro = segundoPlano ? openSync(arquivoDeRegistro, 'a') : null
const avisar = (mensagem) => {
  if (registro !== null) writeSync(registro, `${new Date().toLocaleString('pt-BR')} ${mensagem}\n`)
  else console.log(mensagem)
}
const saidaDosProgramas = registro !== null ? ['ignore', registro, registro] : 'inherit'

// Situação para a tela "Abrindo o sistema..." do ícone (windows/carregando.html), que lê este arquivo.
const estado = (situacao, mensagem = '') => {
  try {
    writeFileSync(path.join(pastaDeLogs, 'estado.js'),
      `window.estadoDoSistema = ${JSON.stringify({ situacao, mensagem, em: Date.now() })}\n`)
  } catch { /* só informativo */ }
}

// Falha inesperada neste programa: sem isto, em segundo plano ele fecharia calado e a tela ficaria em "Abrindo o sistema…".
process.on('uncaughtException', (erro) => {
  try { avisar(`Falha ao ligar o sistema: ${erro?.stack ?? erro}`) } catch { /* sem registro */ }
  estado('erro', 'Falha ao ligar o sistema.')
  process.exit(1)
})

// Trava: o ícone e o início com o Windows podem ser acionados ao mesmo tempo; só um liga o sistema.
const trava = path.join(pastaDeLogs, '.ligando')
const vivo = (pid) => { try { process.kill(pid, 0); return true } catch { return false } }
const pegarTrava = () => {
  try {
    writeFileSync(trava, String(process.pid), { flag: 'wx' })
    return true
  } catch {
    const dono = Number(readFileSync(trava, 'utf8'))
    if (dono && dono !== process.pid && vivo(dono)) return false
    writeFileSync(trava, String(process.pid))
    return true
  }
}
const soltarTrava = () => { try { if (Number(readFileSync(trava, 'utf8')) === process.pid) rmSync(trava) } catch { /* já saiu */ } }
process.on('exit', () => { soltarTrava(); if (registro !== null) closeSync(registro) })

/** Data da última alteração dentro das pastas/arquivos (ignora o que é gerado). */
const ultimaAlteracao = (...alvos) => {
  const ignorar = new Set(['node_modules', '.next', 'out', 'target', 'logs', 'bin'])
  let maior = 0
  const visitar = (alvo) => {
    if (!existsSync(alvo)) return
    const info = statSync(alvo)
    if (!info.isDirectory()) { maior = Math.max(maior, info.mtimeMs); return }
    for (const nome of readdirSync(alvo)) if (!ignorar.has(nome)) visitar(path.join(alvo, nome))
  }
  alvos.forEach(visitar)
  return maior
}
const dataDe = (arquivo) => (arquivo && existsSync(arquivo) ? statSync(arquivo).mtimeMs : 0)
const jarGerado = () => {
  const target = path.join(backend, 'target')
  const nome = existsSync(target) && readdirSync(target).find((arquivo) => arquivo.endsWith('.jar'))
  return nome ? path.join(target, nome) : null
}

/** PORT e HOST do backend/.env, para saber o endereço do sistema. */
const lerEnv = () => {
  const arquivo = path.join(backend, '.env')
  if (!existsSync(arquivo)) return {}
  return Object.fromEntries(readFileSync(arquivo, 'utf8').split(/\r?\n/)
    .map((linha) => linha.match(/^\s*([A-Z_]+)\s*=\s*"?([^"#]*)"?\s*$/)).filter(Boolean).map((m) => [m[1], m[2].trim()]))
}
const env = lerEnv()
const host = env.HOST && env.HOST !== '0.0.0.0' ? env.HOST : '127.0.0.1'
const endereco = `http://${host}:${env.PORT || '5000'}/`

/**
 * O que há na porta do sistema: 'ok' (o sistema responde), 'livre' (nada ligado) ou 'travada' (algo aceita a
 * conexão mas não responde, como uma janela do iniciar.bat pausada por um clique dentro dela).
 */
const situacaoDaPorta = async () => {
  try {
    await fetch(`${endereco}api/categories`, { signal: AbortSignal.timeout(5000) })
    return 'ok'
  } catch (erro) {
    return erro?.name === 'TimeoutError' || erro?.name === 'AbortError' ? 'travada' : 'livre'
  }
}
const respondendo = async () => (await situacaoDaPorta()) === 'ok'
const portaTravada = `A porta ${env.PORT || '5000'} está ocupada por um programa que não responde. Em geral é uma janela preta `
  + 'do iniciar.bat pausada (clicar dentro dela pausa o sistema; aperte Esc nela) ou o npm run dev. Feche essas janelas '
  + '(ou use windows\\desligar-sistema.bat) e abra o sistema de novo.'

/** O motivo de o sistema não ter ligado: as linhas de erro do log do dia, com uma explicação para os casos comuns. */
const motivo = () => {
  let linhas
  try {
    linhas = readFileSync(path.join(pastaDeLogs, 'farmacia-sao-luis.log'), 'utf8').split(/\r?\n/).slice(-600)
  } catch {
    return 'Não há registro em backend/logs.'
  }
  const erros = linhas.filter((l) => / ERROR /.test(l) || l.startsWith('Caused by:'))
  const texto = erros.join('\n')
  const dica = /does not exist|não existe/.test(texto) && /database|banco/.test(texto)
    ? 'O banco de dados informado no backend/.env não existe no PostgreSQL. Confira PGDATABASE (ou DATABASE_URL).'
    : /password authentication|autenticação/.test(texto) ? 'A senha do banco no backend/.env (PGPASSWORD) não confere.'
      : /Connection refused|Connect timed out|Conexão recusada/.test(texto) ? 'O PostgreSQL não está ligado. Ligue o serviço do PostgreSQL e tente de novo.'
        : /Port \d+ (was )?already in use|Address already in use/.test(texto) ? 'Outro programa já está usando a porta do sistema. Feche as janelas do iniciar.bat e do npm run dev.'
          : null
  const detalhe = erros.slice(-3).map((l) => l.length > 300 ? `${l.slice(0, 300)}…` : l).join('\n')
  return `${dica ? `${dica}\n\n` : ''}Detalhes (backend/logs/farmacia-sao-luis.log):\n${detalhe || linhas.slice(-10).join('\n')}`
}

const abrir = () => {
  if (!abrirNavegador) return
  const [comando, args] = windows ? ['cmd', ['/c', 'start', '', endereco]]
    : process.platform === 'darwin' ? ['open', [endereco]] : ['xdg-open', [endereco]]
  spawn(comando, args, { detached: true, stdio: 'ignore' }).on('error', () => undefined).unref()
}

const gerar = (titulo, comando, args, cwd, shell) => {
  avisar(`${titulo}... (só acontece quando o sistema foi atualizado)`)
  estado('preparando', `${titulo}. Depois de uma atualização isso leva alguns minutos.`)
  const resultado = spawnSync(comando, args, { cwd, stdio: saidaDosProgramas, shell })
  if (resultado.status !== 0) {
    avisar(`Não foi possível concluir: ${titulo.toLowerCase()}. Veja a mensagem acima.`)
    estado('erro', `Não foi possível concluir: ${titulo.toLowerCase()}.`)
    process.exit(resultado.status ?? 1)
  }
}

const porta = await situacaoDaPorta()
if (porta === 'ok') {
  estado('pronto')
  avisar(`O sistema já está ligado em ${endereco}`)
  abrir()
  process.exit(0)
}
if (porta === 'travada') {
  estado('erro', portaTravada)
  avisar(portaTravada)
  process.exit(1)
}
if (!pegarTrava()) {
  avisar('O sistema já está sendo ligado; é só aguardar.')
  process.exit(0)
}
// O arquivo guarda só a última vez que o sistema foi ligado. Limpa pelo nome: o Windows não deixa cortar (ftruncate) um
// arquivo aberto para acrescentar. Se não der, segue assim mesmo: o registro nunca pode impedir o sistema de ligar.
if (registro !== null) try { writeFileSync(arquivoDeRegistro, '') } catch { /* fica com o texto anterior */ }

// Bibliotecas das telas: instala de novo só quando a lista mudou (depois de uma atualização do sistema).
const instaladas = path.join(frontend, 'node_modules', '.package-lock.json')
if (dataDe(instaladas) < ultimaAlteracao(path.join(frontend, 'package.json'), path.join(frontend, 'package-lock.json'))) {
  gerar('Instalando as bibliotecas das telas', 'npm', ['install', '--no-audit', '--no-fund'], frontend, windows)
}

const telas = path.join(frontend, 'out', 'index.html')
if (dataDe(telas) < ultimaAlteracao(path.join(frontend, 'src'), path.join(frontend, 'public'),
  path.join(frontend, 'package.json'), path.join(frontend, 'next.config.ts'))) {
  gerar('Gerando as telas', 'npm', ['run', 'build'], frontend, windows)
}
if (dataDe(jarGerado()) < ultimaAlteracao(path.join(backend, 'src', 'main'), path.join(backend, 'pom.xml'))) {
  gerar('Gerando o backend', process.execPath, [path.join(raiz, 'scripts', 'backend.mjs'), 'package'], raiz, false)
}

avisar('Ligando o sistema...')
estado('ligando')
// O sistema registra tudo nos logs do dia (backend/logs). Ele não escreve nesta janela: no Windows, um clique dentro
// de uma janela preta pausa quem escreve nela, e o sistema travaria.
const sistema = spawn(process.execPath, [path.join(raiz, 'scripts', 'backend.mjs'), 'start'],
  { cwd: raiz, stdio: 'ignore', windowsHide: true })
sistema.on('exit', (codigo) => {
  const porque = motivo()
  estado('erro', `O sistema não conseguiu ligar ou foi desligado. ${porque.split('\n')[0]}`)
  avisar(`\nO sistema parou.\n${porque}`)
  process.exit(codigo ?? 1)
})

for (let tentativa = 0; tentativa < 180; tentativa++) {
  await new Promise((pronto) => setTimeout(pronto, 1000))
  if (sistema.exitCode !== null) break
  if (await respondendo()) {
    estado('pronto')
    avisar(segundoPlano ? `Sistema pronto em ${endereco}` : `\nSistema pronto em ${endereco} — para desligar, feche esta janela.\n`)
    soltarTrava()
    abrir()
    break
  }
}
