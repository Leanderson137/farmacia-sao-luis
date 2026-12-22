import type { Caminho, Corpo, Filtro, Metodo, QualquerRota, Resposta, Rota } from '@/comum/api/contrato'
import { Aviso } from '@/comum/utils/erros'

// No desenvolvimento (npm run dev) as telas ficam na porta 5174 e a API na 5000.
// Depois do build o Spring Boot serve as telas e a API no mesmo endereço, então basta "/api".
// Para outro endereço, defina NEXT_PUBLIC_API_URL.
const ENDERECO_DA_API = process.env.NEXT_PUBLIC_API_URL
  || (process.env.NODE_ENV === 'development' ? 'http://localhost:5000/api' : '/api')

/** Erro respondido pela API: a mensagem já vem pronta para mostrar na tela. */
export class ErroDaApi extends Aviso {
  constructor(mensagem: string, readonly status: number) {
    super(mensagem)
    this.name = 'ErroDaApi'
  }
}

type Valores = Record<string, string | number | boolean | null | undefined>
/** O que completa o endereço: os trechos entre chaves (caminho) e o que vem depois do "?" (filtro). */
type Opcoes<R extends string, M extends Metodo> =
  (Caminho<R, M> extends undefined ? { caminho?: undefined } : { caminho: Caminho<R, M> }) & { filtro?: Filtro<R, M> }
/** As opções só podem ser omitidas quando a rota não tem trechos variáveis. */
type Argumentos<R extends string, M extends Metodo> =
  Caminho<R, M> extends undefined ? [opcoes?: Opcoes<R, M>] : [opcoes: Opcoes<R, M>]

/** Endereço completo: endereco('/products/{id}', { caminho: { id } }). */
export const endereco = (rota: QualquerRota, opcoes: { caminho?: object; filtro?: object } = {}): string => {
  const caminho = (opcoes.caminho ?? {}) as Valores
  const url = rota.replace(/\{(\w+)\}/g, (_, nome: string) => encodeURIComponent(String(caminho[nome])))
  const filtro = new URLSearchParams()
  for (const [nome, valor] of Object.entries((opcoes.filtro ?? {}) as Valores)) {
    if (valor !== undefined && valor !== null && valor !== '') filtro.set(nome, String(valor))
  }
  const texto = filtro.toString()
  return `${ENDERECO_DA_API}${url}${texto ? `?${texto}` : ''}`
}

/** Uma consulta que passa disto travou. Gravações não têm limite: podem ter sido feitas, e desistir convidaria a repetir. */
const ESPERA_DA_CONSULTA = 60_000

/** Por que a chamada nem chegou a ter resposta. */
const semResposta = (metodo: Metodo, erro: unknown): Aviso => {
  if (erro instanceof DOMException && erro.name === 'TimeoutError') return new Aviso('O servidor demorou demais para responder. Tente de novo.')
  return new Aviso('Não foi possível falar com o servidor. Verifique se o sistema está ligado'
    + (metodo === 'get' ? '.' : ' e, antes de repetir, confira se o registro já foi feito.'))
}

/** Faz a chamada. O sistema não tem login, então nenhuma credencial é enviada. */
const chamar = async <T>(metodo: Metodo, url: string, corpo?: BodyInit, tipo = 'application/json'): Promise<T> => {
  let resposta: Response
  try {
    resposta = await fetch(url, {
      method: metodo.toUpperCase(), body: corpo, headers: { 'Content-Type': tipo },
      signal: metodo === 'get' ? AbortSignal.timeout(ESPERA_DA_CONSULTA) : undefined
    })
  } catch (erro) {
    throw semResposta(metodo, erro)
  }
  if (!resposta.ok) {
    const erro = await resposta.json().catch(() => null) as { message?: string } | null
    throw new ErroDaApi(erro?.message || 'Erro ao se comunicar com o servidor.', resposta.status)
  }
  if (resposta.status === 204) return undefined as T
  try {
    return await resposta.json() as T
  } catch {
    throw new Aviso('O servidor respondeu algo que esta tela não entende. Recarregue a página.')
  }
}

/**
 * Cliente HTTP da API. O contrato diz o que cada rota recebe e devolve, então o tipo sai sozinho:
 * api.get('/products/{id}', { caminho: { id } }) devolve um ProdutoDetalheResponse.
 */
export const api = {
  get: <R extends Rota<'get'>>(rota: R, ...[opcoes]: Argumentos<R, 'get'>) =>
    chamar<Resposta<R, 'get'>>('get', endereco(rota, opcoes)),
  post: <R extends Rota<'post'>>(rota: R, corpo: Corpo<R, 'post'>, ...[opcoes]: Argumentos<R, 'post'>) =>
    chamar<Resposta<R, 'post'>>('post', endereco(rota, opcoes), JSON.stringify(corpo)),
  put: <R extends Rota<'put'>>(rota: R, corpo: Corpo<R, 'put'>, ...[opcoes]: Argumentos<R, 'put'>) =>
    chamar<Resposta<R, 'put'>>('put', endereco(rota, opcoes), JSON.stringify(corpo)),
  patch: <R extends Rota<'patch'>>(rota: R, corpo: Corpo<R, 'patch'>, ...[opcoes]: Argumentos<R, 'patch'>) =>
    chamar<Resposta<R, 'patch'>>('patch', endereco(rota, opcoes), JSON.stringify(corpo)),
  /** PATCH sem dados (ex.: marcar todos os alertas como vistos). */
  marcar: <R extends Rota<'patch'>>(rota: R, ...[opcoes]: Argumentos<R, 'patch'>) =>
    chamar<Resposta<R, 'patch'>>('patch', endereco(rota, opcoes), '{}'),
  delete: <R extends Rota<'delete'>>(rota: R, ...[opcoes]: Argumentos<R, 'delete'>) =>
    chamar<Resposta<R, 'delete'>>('delete', endereco(rota, opcoes)),
  /** Ação sem dados: POST com o corpo vazio (ex.: enviar pedido, fazer backup agora). */
  acionar: <R extends Rota<'post'>>(rota: R, ...[opcoes]: Argumentos<R, 'post'>) =>
    chamar<Resposta<R, 'post'>>('post', endereco(rota, opcoes), '{}'),
  /** Envia um arquivo inteiro no corpo. */
  enviarArquivo: <R extends Rota<'post'>>(rota: R, arquivo: Blob, ...[opcoes]: Argumentos<R, 'post'>) =>
    chamar<Resposta<R, 'post'>>('post', endereco(rota, opcoes), arquivo, 'application/octet-stream')
}
