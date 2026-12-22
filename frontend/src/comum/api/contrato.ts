import type { components, paths } from '@/comum/api/esquema'

/**
 * Tipos da API, tirados do contrato que o backend publica (contrato/openapi.json → "npm run tipos" → esquema.ts).
 * Nada aqui é escrito à mão: se um Request ou Response mudar no backend, o TypeScript aponta as telas afetadas.
 */

/** Os Requests e Responses do backend, pelo mesmo nome. Ex.: Esquemas['ProdutoResponse']. */
export type Esquemas = components['schemas']

export type Metodo = 'get' | 'post' | 'put' | 'patch' | 'delete'

/** As rotas da API que têm esse método, escritas sem o "/api". Ex.: '/products/{id}'. */
export type Rota<M extends Metodo> = {
  [P in keyof paths]: P extends `/api${infer R}` ? (paths[P][M] extends object ? R : never) : never
}[keyof paths]

/** Qualquer rota, de qualquer método. */
export type QualquerRota = { [P in keyof paths]: P extends `/api${infer R}` ? R : never }[keyof paths]

type Operacao<R extends string, M extends Metodo> = `/api${R}` extends keyof paths ? paths[`/api${R}`][M] : never

type Json<T> = T extends { content: { 'application/json': infer C } } ? C : never

/** O que a rota devolve quando dá certo (200 ou 201). */
export type Resposta<R extends string, M extends Metodo> =
  Operacao<R, M> extends { responses: infer S } ? Json<S[keyof S]> : never

/** O que a rota recebe no corpo. */
export type Corpo<R extends string, M extends Metodo> = Operacao<R, M> extends { requestBody: infer B } ? Json<B> : never

/** Os trechos variáveis do endereço. Ex.: { id: string } em '/products/{id}'. */
export type Caminho<R extends string, M extends Metodo> =
  Operacao<R, M> extends { parameters: { path: infer P extends object } } ? { [K in keyof P]: string | number } : undefined

/** Os filtros aceitos depois do "?". Campo vazio, null ou undefined não vai no endereço. */
export type Filtro<R extends string, M extends Metodo = 'get'> =
  Operacao<R, M> extends { parameters: { query?: infer Q } } ? { [K in keyof Q]?: string | number | boolean | null } : never
