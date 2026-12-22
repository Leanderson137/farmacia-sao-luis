import type { Esquemas, Filtro } from '@/comum/api/contrato'

/** Tipos da API de produtos e categorias (os mesmos nomes do backend). */
export type ProdutoResponse = Esquemas['ProdutoResponse']
export type ProdutoDetalheResponse = Esquemas['ProdutoDetalheResponse']
export type LoteDoProdutoResponse = Esquemas['LoteDoProdutoResponse']
export type ProdutoRequest = Esquemas['ProdutoRequest']
export type CategoriaResponse = Esquemas['CategoriaResponse']
export type ProdutosSituacoesResponse = Esquemas['ProdutosSituacoesResponse']

export type ProdutoFiltro = Filtro<'/products'>
