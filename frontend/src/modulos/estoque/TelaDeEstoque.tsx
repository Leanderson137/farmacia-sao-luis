import { useState } from 'react'
import { Abas, CabecalhoDaPagina } from '@/comum/componentes'
import { Layout } from '@/comum/layout/Layout'
import { useParametros } from '@/comum/navegacao/navegacao'
import { AbaTabelaAnvisa } from './anvisa/AbaTabelaAnvisa'
import { AbaInventario } from './inventario/AbaInventario'
import { AbaMovimentacoes } from './movimentacoes/AbaMovimentacoes'
import { AbaProdutos } from './produtos/AbaProdutos'
import { AbaValidade } from './validade/AbaValidade'
import '@/comum/estilos/listas.css'

const abas = [
  { value: 'produtos', label: 'Produtos e lotes' },
  { value: 'validade', label: 'Validade' },
  { value: 'movimentacoes', label: 'Movimentações' },
  { value: 'inventario', label: 'Inventário' },
  { value: 'anvisa', label: 'Tabela ANVISA' }
] as const

type Aba = typeof abas[number]['value']

/** Estoque reúne produtos, validade, movimentações, inventário e a consulta à tabela da ANVISA. */
export const TelaDeEstoque = () => {
  // As ações da aba de produtos aparecem ao lado do título (ver AbaProdutos).
  const [headerSlot, setHeaderSlot] = useState<HTMLElement | null>(null)
  const [params, setParams] = useParametros()
  const tab = (abas.some((t) => t.value === params.get('aba')) ? params.get('aba') : 'produtos') as Aba
  return (
    <Layout>
      <CabecalhoDaPagina title="Estoque" actions={tab === 'produtos' ? <div ref={setHeaderSlot} className="stk-header-actions" /> : undefined} />
      <Abas value={tab} onChange={(value) => setParams({ aba: value }, { replace: true })} items={[...abas]} />
      {tab === 'produtos' && <AbaProdutos header={headerSlot} />}
      {tab === 'validade' && <AbaValidade />}
      {tab === 'movimentacoes' && <AbaMovimentacoes />}
      {tab === 'inventario' && <AbaInventario />}
      {tab === 'anvisa' && <AbaTabelaAnvisa />}
    </Layout>
  )
}
