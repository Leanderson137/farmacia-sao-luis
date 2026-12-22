import type { Esquemas, Filtro } from '@/comum/api/contrato'

/** Tipos da API do estoque: lotes, movimentações, validade e inventário. */
export type LoteRequest = Esquemas['LoteRequest']
export type DescarteRequest = Esquemas['DescarteRequest']
export type MovimentacaoResponse = Esquemas['MovimentacaoResponse']
export type MovimentacaoRequest = Esquemas['MovimentacaoRequest']
export type InventarioItemResponse = Esquemas['InventarioItemResponse']
export type InventarioRequest = Esquemas['InventarioRequest']
export type ContagemRequest = Esquemas['ContagemRequest']

export type MovimentacaoFiltro = Filtro<'/movements'>
export type AlertaFiltro = Filtro<'/alerts'>
