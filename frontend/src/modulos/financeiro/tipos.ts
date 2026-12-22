import type { Esquemas, Filtro } from '@/comum/api/contrato'

/** Tipos da API do financeiro. */
export type ContaFinanceiraResponse = Esquemas['ContaFinanceiraResponse']
export type ContaFinanceiraRequest = Esquemas['ContaFinanceiraRequest']
export type PlanoDeContasResponse = Esquemas['PlanoDeContasResponse']
export type PlanoDeContasRequest = Esquemas['PlanoDeContasRequest']
export type ContaPagarResponse = Esquemas['ContaPagarResponse']
export type ContaPagarRequest = Esquemas['ContaPagarRequest']
export type AjusteRequest = Esquemas['AjusteRequest']
export type PagamentoRequest = Esquemas['PagamentoRequest']
export type ContaReceberResponse = Esquemas['ContaReceberResponse']
export type ContaReceberRequest = Esquemas['ContaReceberRequest']
export type RecebimentoRequest = Esquemas['RecebimentoRequest']
export type RecebimentoEmLoteRequest = Esquemas['RecebimentoEmLoteRequest']
export type LancamentoResponse = Esquemas['LancamentoResponse']
export type LancamentoRequest = Esquemas['LancamentoRequest']
export type TaxasRequest = Esquemas['TaxasRequest']
type FluxoCaixaResponse = Esquemas['FluxoCaixaResponse']
export type GastoFixoResponse = Esquemas['GastoFixoResponse']
export type GastoFixoRequest = Esquemas['GastoFixoRequest']

export type ContaPagarFiltro = Filtro<'/finance/payables'>
export type ContaReceberFiltro = Filtro<'/finance/receivables'>
export type LancamentoFiltro = Filtro<'/finance/transactions'>

/** Um dia do fluxo de caixa. */
export type DiaDoFluxo = FluxoCaixaResponse['days'][number]
/** Período em datas "AAAA-MM-DD". */
export type Periodo = { start: string; end: string }
