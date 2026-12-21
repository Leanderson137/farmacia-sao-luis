// Roda o backend (Java/Spring Boot, com Maven) a partir da raiz, no Windows ou no Linux/macOS.
//   node scripts/backend.mjs run                     liga a API (mvnw spring-boot:run)
//   node scripts/backend.mjs package                 gera o .jar em backend/target (sem rodar os testes)
//   node scripts/backend.mjs test                    roda os testes
//   node scripts/backend.mjs start                   liga o .jar gerado pelo build
//   node scripts/backend.mjs tarefa <nome> [opções]  tarefa de manutenção, ex.: tarefa zerarDados --yes
//   node scripts/backend.mjs <qualquer coisa>        repassa ao Maven, ex.: clean
import { spawn } from 'node:child_process'
import { createWriteStream, existsSync, readdirSync } from 'node:fs'
import path from 'node:path'

const backend = path.resolve(import.meta.dirname, '..', 'backend')
const windows = process.platform === 'win32'
const [acao, ...resto] = process.argv.slice(2)

// No Windows o comando passa pelo cmd: argumentos com espaço precisam de aspas.
const arg = (valor) => (windows && /[\s"]/.test(valor) ? `"${valor.replace(/"/g, '\\"')}"` : valor)

let command = windows ? 'mvnw.cmd' : './mvnw'
let commandArgs
switch (acao) {
  case 'run':
    commandArgs = ['spring-boot:run']
    break
  case 'package':
    commandArgs = ['-DskipTests', 'package']
    break
  case 'test':
    commandArgs = ['test']
    break
  case 'tarefa': {
    const [nome, ...opcoes] = resto
    const tarefas = ['estoqueTeste', 'zerarDados', 'bancoReset', 'migrar']
    if (!tarefas.includes(nome)) {
      console.error(`Informe a tarefa: ${tarefas.join(', ')}. Ex.: npm run tarefa -- zerarDados --yes`)
      process.exit(1)
    }
    commandArgs = ['-q', 'spring-boot:run', `-Dspring-boot.run.jvmArguments=-Dtarefa=${nome}`]
    if (opcoes.length) commandArgs.push(arg(`-Dspring-boot.run.arguments=${opcoes.join(' ')}`))
    break
  }
  case 'start': {
    const target = path.join(backend, 'target')
    const jar = existsSync(target) && readdirSync(target).find((name) => name.endsWith('.jar'))
    if (!jar) {
      console.error('O backend ainda não foi gerado. Rode antes: npm run build')
      process.exit(1)
    }
    command = 'java'
    commandArgs = ['-jar', arg(path.join(target, jar))]
    break
  }
  default:
    if (!acao) {
      console.error('Uso: node scripts/backend.mjs run | package | test | start | tarefa <nome> [opções]')
      process.exit(1)
    }
    commandArgs = [acao, ...resto].map(arg)
}

// A saída também fica gravada em backend/ultima-execucao.log, para conferir depois o que aconteceu.
const log = createWriteStream(path.join(backend, 'ultima-execucao.log'))
const child = spawn(command, commandArgs, { cwd: backend, stdio: ['inherit', 'pipe', 'pipe'], shell: windows })
child.stdout.on('data', (chunk) => { process.stdout.write(chunk); log.write(chunk) })
child.stderr.on('data', (chunk) => { process.stderr.write(chunk); log.write(chunk) })
child.on('exit', (code) => log.end(() => process.exit(code ?? 1)))
