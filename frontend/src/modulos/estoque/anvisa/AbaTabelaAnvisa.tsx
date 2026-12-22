import { useState } from 'react'
import { PackagePlus, Search } from 'lucide-react'
import { BarraDaSecao, Carregando, Cartao, MensagemDeErro, Selo, Tabela, Vazio } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { useValorAtrasado } from '@/comum/hooks/useValorAtrasado'
import { Link } from '@/comum/navegacao/navegacao'
import { formatarData, formatarDinheiro } from '@/comum/utils/formato'
import { catalogoApi, type CatalogoResponse } from '@/modulos/anvisa'
import { FormularioDeProduto, produtosApi } from '@/modulos/produtos'
import { CadastrarTodos } from './CadastrarTodos'

const corDaTarja = (tarja: string | null): 'red' | 'gray' | 'yellow' => {
  if (!tarja) return 'gray'
  if (/preta|restri/i.test(tarja)) return 'red'
  if (/vermelha/i.test(tarja)) return 'yellow'
  return 'gray'
}

const MINIMO_DE_LETRAS = 3

/**
 * Consulta à lista de preços da CMED (com a situação do registro na ANVISA).
 * Daqui o produto é cadastrado já preenchido; preço de venda, categoria e estoque ficam com a farmácia.
 */
export const AbaTabelaAnvisa = () => {
  const status = useConsulta(() => catalogoApi.situacao())
  const categories = useConsulta(() => produtosApi.categorias())
  const [term, setTerm] = useState('')
  const [creating, setCreating] = useState<CatalogoResponse | null>(null)
  const [bulkOpen, setBulkOpen] = useState(false)
  const query = useValorAtrasado(term.trim(), 300)
  const { data: results, loading, error, reload } = useConsulta(
    () => query.length < MINIMO_DE_LETRAS ? Promise.resolve(null) : catalogoApi.pesquisar(query), [query])

  const prices = status.data?.cmedPrices
  if (!status.data) return status.loading ? <Carregando /> : <MensagemDeErro message={status.error} />

  if (!prices) {
    return (
      <Cartao title="Tabela da ANVISA ainda não importada">
        <p className="mb-2">Importe a lista de preços da CMED para pesquisar medicamentos por nome, princípio ativo ou código de barras e cadastrar produtos já preenchidos.</p>
        <Link to="/configuracoes?aba=tabelas" className="btn btn-primary">Importar tabelas</Link>
      </Cartao>
    )
  }

  return (
    <>
      <BarraDaSecao
        hint={`Lista da CMED publicada em ${prices.publishedAt ?? '—'} · ${prices.rowCount.toLocaleString('pt-BR')} apresentações · Preço Fábrica com ICMS de ${prices.icmsRate}%. O PF é o máximo que o distribuidor pode cobrar da farmácia.`}
        actions={<button type="button" className="btn btn-primary" onClick={() => setBulkOpen(true)}><PackagePlus size={16} />Cadastrar todos no estoque</button>}
      />
      <div className="stk">
        <label className="stk-search mb-3" style={{ maxWidth: 720 }}>
          <Search size={17} strokeWidth={1.7} />
          <input value={term} onChange={(event) => setTerm(event.target.value)} placeholder="Nome, princípio ativo, laboratório ou código de barras" aria-label="Pesquisar na tabela" autoFocus />
        </label>
      </div>
      <MensagemDeErro message={error || categories.error} />
      {term.trim().length < MINIMO_DE_LETRAS ? (
        <Vazio>Digite pelo menos 3 letras ou bipe um código de barras.</Vazio>
      ) : !results ? (loading || query !== term.trim() ? <Carregando /> : null) : results.length === 0 ? (
        <Vazio>Nada encontrado na lista da CMED.</Vazio>
      ) : (
        <Cartao flush>
          <Tabela>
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
                  <td>{item.tarja ? <Selo tone={corDaTarja(item.tarja)}>{String(item.tarja).replace(/^Tarja /, '')}</Selo> : <span className="muted">—</span>}</td>
                  <td className="num">{item.pf === null ? '—' : formatarDinheiro(item.pf)}</td>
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
          </Tabela>
        </Cartao>
      )}
      {status.data?.anvisaRegistrations && (
        <p className="small text-secondary mt-3 mb-0">
          Situação do registro: dados abertos da ANVISA importados em {formatarData(status.data.anvisaRegistrations.importedAt)}.
        </p>
      )}

      {bulkOpen && <CadastrarTodos total={prices.rowCount} hasPmc={(prices.withPmc ?? 0) > 0} onClose={() => setBulkOpen(false)} onDone={() => void reload()} />}
      {creating && (
        <FormularioDeProduto product={null} draft={creating} categories={categories.data ?? []}
          onClose={() => setCreating(null)} onSaved={() => { setCreating(null); void reload() }} />
      )}
    </>
  )
}
