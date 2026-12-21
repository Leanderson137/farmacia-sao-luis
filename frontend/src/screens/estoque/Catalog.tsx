import { useEffect, useState } from 'react'
import { Link } from '@/lib/navigation'
import { PackagePlus, Search } from 'lucide-react'
import ProductForm from '@/screens/estoque/ProductForm'
import { Badge, Card, Empty, ErrorMessage, Field, Loading, Modal, SectionBar, Table } from '@/components/ui'
import { useAction, useApi } from '@/hooks/useApi'
import { catalogApi, productsApi, type Row } from '@/services/adminApi'
import { date, money, number } from '@/utils/format'

const tarjaTone = (tarja: string | null): 'red' | 'gray' | 'yellow' => {
  if (!tarja) return 'gray'
  if (/preta|restri/i.test(tarja)) return 'red'
  if (/vermelha/i.test(tarja)) return 'yellow'
  return 'gray'
}

/**
 * Consulta à lista de preços da CMED (com a situação do registro na ANVISA).
 * Daqui o produto é cadastrado já preenchido; preço de venda, categoria e estoque ficam com a farmácia.
 */
const Catalog = () => {
  const status = useApi(() => catalogApi.status())
  const categories = useApi(() => productsApi.categories())
  const [term, setTerm] = useState('')
  const [results, setResults] = useState<Row[] | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [creating, setCreating] = useState<Row | null>(null)
  const [bulkOpen, setBulkOpen] = useState(false)
  const [refresh, setRefresh] = useState(0)

  useEffect(() => {
    const query = term.trim()
    if (query.length < 3) { setResults(null); return }
    let active = true
    setLoading(true)
    const timer = setTimeout(() => {
      catalogApi.search(query)
        .then((rows) => { if (active) { setResults(rows); setError('') } })
        .catch((err: Error) => { if (active) setError(err.message) })
        .finally(() => { if (active) setLoading(false) })
    }, 300)
    return () => { active = false; clearTimeout(timer) }
  }, [term, refresh])

  const prices = status.data?.cmedPrices
  if (status.loading && !status.data) return <Loading />

  if (!prices) {
    return (
      <Card title="Tabela da ANVISA ainda não importada">
        <p className="mb-2">Importe a lista de preços da CMED para pesquisar medicamentos por nome, princípio ativo ou código de barras e cadastrar produtos já preenchidos.</p>
        <Link to="/configuracoes?aba=tabelas" className="btn btn-primary">Importar tabelas</Link>
      </Card>
    )
  }

  return (
    <>
      <SectionBar
        hint={`Lista da CMED publicada em ${prices.publishedAt ?? '—'} · ${prices.rowCount.toLocaleString('pt-BR')} apresentações · Preço Fábrica com ICMS de ${prices.icmsRate}%. O PF é o máximo que o distribuidor pode cobrar da farmácia.`}
        actions={<button type="button" className="btn btn-primary" onClick={() => setBulkOpen(true)}><PackagePlus size={16} />Cadastrar todos no estoque</button>}
      />
      <div className="pdv-search mb-3" style={{ maxWidth: 720 }}>
        <Search size={18} strokeWidth={1.75} />
        <input value={term} onChange={(event) => setTerm(event.target.value)} placeholder="Nome, princípio ativo, laboratório ou código de barras" aria-label="Pesquisar na tabela" autoFocus />
      </div>
      <ErrorMessage message={error} />
      {loading && !results ? <Loading /> : results === null ? (
        <Empty>Digite pelo menos 3 letras ou bipe um código de barras.</Empty>
      ) : results.length === 0 ? (
        <Empty>Nada encontrado na lista da CMED.</Empty>
      ) : (
        <Card flush>
          <Table>
            <thead><tr><th>Medicamento</th><th>Laboratório</th><th>Código de barras</th><th>Tipo</th><th>Tarja</th><th className="num">Preço Fábrica</th><th>Registro</th><th /></tr></thead>
            <tbody>
              {results.map((item) => (
                <tr key={item.ggrem}>
                  <td>
                    <span className="fw-medium">{item.productName}</span>
                    <div className="muted">{item.presentation}</div>
                    {item.hospitalOnly && <div className="muted">Uso hospitalar</div>}
                  </td>
                  <td className="muted">{item.laboratory}</td>
                  <td className="muted">{item.ean1}</td>
                  <td className="muted">{item.productType ?? '—'}</td>
                  <td>{item.tarja ? <Badge tone={tarjaTone(item.tarja)}>{String(item.tarja).replace(/^Tarja /, '')}</Badge> : <span className="muted">—</span>}</td>
                  <td className="num">{item.pf === null ? '—' : money(item.pf)}</td>
                  <td className="muted">
                    {item.registrationStatus ?? '—'}
                    {item.registrationExpiresOn && <div>vence {item.registrationExpiresOn}</div>}
                  </td>
                  <td className="text-end">
                    {item.productId
                      ? <span className="muted">Já cadastrado</span>
                      : <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => setCreating(item)}>Cadastrar</button>}
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        </Card>
      )}
      {status.data?.anvisaRegistrations && (
        <p className="small text-secondary mt-3 mb-0">
          Situação do registro: dados abertos da ANVISA importados em {date(status.data.anvisaRegistrations.importedAt)}.
        </p>
      )}

      <BulkRegisterModal open={bulkOpen} total={prices.rowCount} hasPmc={prices.withPmc > 0} onClose={() => setBulkOpen(false)} onDone={() => setRefresh((n) => n + 1)} />

      <ProductForm
        open={Boolean(creating)}
        product={null}
        draft={creating}
        categories={categories.data ?? []}
        onClose={() => setCreating(null)}
        onSaved={() => {
          const ggrem = creating?.ggrem
          setCreating(null)
          setResults((rows) => rows?.map((row) => row.ggrem === ggrem ? { ...row, productId: 'novo' } : row) ?? null)
        }}
      />
    </>
  )
}

/** Cadastra de uma vez todas as apresentações da lista, com estoque zero; tudo pode ser editado depois. */
const BulkRegisterModal = ({ open, total, hasPmc, onClose, onDone }: { open: boolean; total: number; hasPmc: boolean; onClose: () => void; onDone: () => void }) => {
  const [minimumStock, setMinimumStock] = useState('20')
  const [alertDays, setAlertDays] = useState('15')
  const [result, setResult] = useState<Row | null>(null)
  const action = useAction()

  useEffect(() => { if (open) { setResult(null); action.setError('') } }, [open]) // eslint-disable-line react-hooks/exhaustive-deps

  const submit = async () => {
    const summary = await action.run(() => catalogApi.registerAll({
      minimumStock: Number(minimumStock), alertDaysBeforeExpiry: Number(alertDays)
    }))
    if (summary) { setResult(summary); onDone() }
  }

  return (
    <Modal open={open} title="Cadastrar todos no estoque" onClose={onClose} footer={result
      ? <button type="button" className="btn btn-primary" onClick={onClose}>Fechar</button>
      : <>
        <button type="button" className="btn btn-outline-secondary" onClick={onClose}>Cancelar</button>
        <button type="button" className="btn btn-primary" onClick={() => void submit()} disabled={action.busy}>{action.busy ? 'Cadastrando…' : 'Cadastrar'}</button>
      </>}>
      <ErrorMessage message={action.error} />
      {result ? (
        <div>
          <p className="mb-2"><strong>{number(result.created)}</strong> produtos cadastrados com estoque zero, todos inativos até a primeira entrada.</p>
          {result.updatedPrices > 0 && <p className="mb-2">{number(result.updatedPrices)} produtos já cadastrados tiveram o preço atualizado pela lista nova.</p>}
          {result.skippedDuplicatedBarcode > 0 && <p className="mb-2 small text-secondary">{number(result.skippedDuplicatedBarcode)} apresentações ficaram de fora porque repetem um código de barras já cadastrado.</p>}
          <p className="mb-0 small text-secondary">O produto passa a ativo e aparece na venda quando você lança a nota de entrada em Compras.</p>
        </div>
      ) : (
        <>
          <p>
            Cada uma das {number(total)} apresentações da lista vira um produto, já com nome, princípio ativo, fabricante,
            código de barras, registro, tarja, receita e categoria. Nenhuma quantidade é lançada.
          </p>
          <div className="form-grid">
            <Field label="Estoque mínimo"><input type="number" min={0} className="form-control" value={minimumStock} onChange={(e) => setMinimumStock(e.target.value)} /></Field>
            <Field label="Alerta de validade (dias)"><input type="number" min={1} className="form-control" value={alertDays} onChange={(e) => setAlertDays(e.target.value)} /></Field>
          </div>
          <div className="callout info mt-1">
            {hasPmc
              ? 'Preço de venda: o PMC (preço máximo ao consumidor) da lista.'
              : 'Preço de venda: o preço máximo da lista. Esta lista (PMVG) não traz o PMC, então é usado o Preço Fábrica, o maior preço máximo que ela tem. Ao importar a lista PMC, rode de novo: os preços que você não alterou passam para o PMC.'}
          </div>
          <p className="mt-2 mb-0">Todos entram <strong>inativos</strong>: não aparecem na venda. Cada produto fica ativo sozinho na primeira nota de entrada lançada em Compras.</p>
          <p className="small text-secondary mt-2 mb-0">Produtos já cadastrados não são duplicados. Tudo pode ser alterado depois, produto a produto.</p>
        </>
      )}
    </Modal>
  )
}

export default Catalog
