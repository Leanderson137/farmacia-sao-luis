import type { Esquemas, Filtro } from '@/comum/api/contrato'

/** Tipos da API de vendas: PDV, histórico, devoluções e campanhas. */
export type VendaRequest = Esquemas['VendaRequest']
export type VendaRegistradaResponse = Esquemas['VendaRegistradaResponse']
export type ComprovanteResponse = Esquemas['ComprovanteResponse']
export type DevolucaoRequest = Esquemas['DevolucaoRequest']
export type CampanhaResponse = Esquemas['CampanhaResponse']
export type CampanhaRequest = Esquemas['CampanhaRequest']

export type VendaFiltro = Filtro<'/sales'>
