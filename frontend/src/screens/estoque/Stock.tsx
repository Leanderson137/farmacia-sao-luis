import { useSearchParams } from '@/lib/navigation'
import Layout from '@/components/Layout'
import { PageHeader, Tabs } from '@/components/ui'
import Products from '@/screens/estoque/Products'
import Movements from '@/screens/estoque/Movements'
import Alerts from '@/screens/estoque/Alerts'
import Inventory from '@/screens/estoque/Inventory'
import Catalog from '@/screens/estoque/Catalog'
import '@/screens/estoque/Estoque.css'

const tabs = [
  { value: 'produtos', label: 'Produtos e lotes' },
  { value: 'validade', label: 'Validade' },
  { value: 'movimentacoes', label: 'Movimentações' },
  { value: 'inventario', label: 'Inventário' },
  { value: 'anvisa', label: 'Tabela ANVISA' }
] as const
type Tab = typeof tabs[number]['value']

/** Estoque reúne produtos, validade, movimentações, inventário e a consulta à tabela da ANVISA. */
const Stock = () => {
  const [params, setParams] = useSearchParams()
  const tab = (tabs.some((t) => t.value === params.get('aba')) ? params.get('aba') : 'produtos') as Tab
  return (
    <Layout>
      {/* As ações da aba de produtos aparecem aqui, ao lado do título (ver Products.tsx). */}
      <PageHeader title="Estoque" actions={tab === 'produtos' ? <div id="stk-header-actions" className="stk-header-actions" /> : undefined} />
      <Tabs value={tab} onChange={(value) => setParams({ aba: value }, { replace: true })} items={[...tabs]} />
      {tab === 'produtos' && <Products />}
      {tab === 'validade' && <Alerts />}
      {tab === 'movimentacoes' && <Movements />}
      {tab === 'inventario' && <Inventory />}
      {tab === 'anvisa' && <Catalog />}
    </Layout>
  )
}

export default Stock
