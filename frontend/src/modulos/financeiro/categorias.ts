import type { PlanoDeContasResponse } from './tipos'

/** As categorias que a pessoa pode escolher numa despesa (transferência e reembolso de venda são lançados pelo sistema). */
export const categoriasDeDespesa = (chart: PlanoDeContasResponse[]): PlanoDeContasResponse[] =>
  chart.filter((c) => c.kind === 'expense' && c.systemKey !== 'transfer' && c.systemKey !== 'sale_refund')

/** Linhas do resultado (DRE) a que uma categoria pode pertencer. */
export const gruposDoResultado: Record<string, string> = {
  receita_bruta: 'Receita bruta', deducoes: 'Deduções (impostos)', cmv: 'Custo dos remédios', despesa_pessoal: 'Pessoal', despesa_ocupacao: 'Ocupação',
  despesa_administrativa: 'Administrativa', despesa_comercial: 'Comercial', despesa_financeira: 'Financeira', receita_financeira: 'Receita financeira',
  outras_receitas: 'Outras receitas', outras_despesas: 'Outras despesas', nao_operacional: 'Fora do resultado'
}
