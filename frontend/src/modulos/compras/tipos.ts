import type { Esquemas, Filtro } from '@/comum/api/contrato'

export type NotaEntradaRequest = Esquemas['NotaEntradaRequest']
export type PedidoCompraDetalheResponse = Esquemas['PedidoCompraDetalheResponse']
export type PedidoCompraRequest = Esquemas['PedidoCompraRequest']
export type FornecedorResponse = Esquemas['FornecedorResponse']
export type FornecedorRequest = Esquemas['FornecedorRequest']

export type NotaEntradaFiltro = Filtro<'/purchases/receipts'>
export type PedidoCompraFiltro = Filtro<'/purchases/orders'>
export type FornecedorFiltro = Filtro<'/suppliers'>
