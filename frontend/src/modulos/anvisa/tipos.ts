import type { Esquemas } from '@/comum/api/contrato'

/** Tipos da API das tabelas da ANVISA e da CMED. */
export type CatalogoResponse = Esquemas['CatalogoResponse']
export type RascunhoResponse = Esquemas['RascunhoResponse']
export type CadastroEmMassaRequest = Esquemas['CadastroEmMassaRequest']
export type CadastroEmMassaResponse = Esquemas['CadastroEmMassaResponse']

/** Resultado de uma importação: a lista de preços da CMED ou os registros da ANVISA. */
export type ImportacaoResponse = Esquemas['ListaDePrecos'] | Esquemas['Registros']
