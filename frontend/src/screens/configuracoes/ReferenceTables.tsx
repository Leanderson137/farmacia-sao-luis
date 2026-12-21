import { useRef, useState } from 'react'
import { Link } from '@/lib/navigation'
import { Upload } from 'lucide-react'
import { Card, ErrorMessage, Field, Loading, SectionBar, Table } from '@/components/ui'
import { useAction, useApi } from '@/hooks/useApi'
import { catalogApi, type Row } from '@/services/adminApi'
import { dateTime } from '@/utils/format'

const tables: Array<{ key: 'cmedPrices' | 'anvisaRegistrations'; label: string; source: string }> = [
  { key: 'cmedPrices', label: 'Lista de preços da CMED', source: 'Planilha .xlsx (lista PF/PMVG ou PMC)' },
  { key: 'anvisaRegistrations', label: 'Registros de medicamentos', source: 'Dados abertos da ANVISA, arquivo .csv' }
]

/**
 * Importação das tabelas públicas da ANVISA/CMED. O tipo de arquivo é reconhecido pelo conteúdo.
 * Cada importação substitui a anterior; os produtos cadastrados não mudam.
 */
const ReferenceTables = () => {
  const status = useApi(() => catalogApi.status())
  const inputRef = useRef<HTMLInputElement>(null)
  const [file, setFile] = useState<File | null>(null)
  const [icmsRate, setIcmsRate] = useState('20')
  const [result, setResult] = useState<Row | null>(null)
  const action = useAction()

  const importFile = async () => {
    if (!file) return
    setResult(null)
    const imported = await action.run(() => catalogApi.importFile(file, icmsRate))
    if (imported) {
      setResult(imported)
      setFile(null)
      if (inputRef.current) inputRef.current.value = ''
      void status.reload()
    }
  }

  if (status.loading && !status.data) return <Loading />

  return (
    <>
      <SectionBar hint="Tabelas públicas usadas para cadastrar medicamentos já preenchidos e conferir o Preço Fábrica nas compras. A CMED publica uma lista nova todo mês; importe a mais recente." />
      <Card flush>
        <Table>
          <thead><tr><th>Tabela</th><th>Arquivo</th><th>Publicada</th><th className="num">Itens</th><th>Importada em</th></tr></thead>
          <tbody>
            {tables.map((table) => {
              const info = status.data?.[table.key]
              return (
                <tr key={table.key}>
                  <td><span className="fw-medium">{table.label}</span><div className="muted">{table.source}</div></td>
                  <td className="muted">{info?.fileName ?? 'Não importada'}</td>
                  <td className="muted">{info?.publishedAt ?? '—'}</td>
                  <td className="num">{info ? Number(info.rowCount).toLocaleString('pt-BR') : '—'}</td>
                  <td className="muted">{info ? dateTime(info.importedAt) : '—'}</td>
                </tr>
              )
            })}
          </tbody>
        </Table>
      </Card>

      <Card title="Importar arquivo">
        <ErrorMessage message={action.error} />
        {result && (
          <div className="alert alert-success py-2 small">
            {result.kind === 'cmed_prices'
              ? <>Lista da CMED importada: {Number(result.rows).toLocaleString('pt-BR')} apresentações (publicada em {result.publishedAt ?? '—'}).{!result.hasPmc && ' Esta lista não traz PMC; o PMC dos produtos continua como está.'} <Link to="/estoque?aba=anvisa">Consultar a tabela</Link></>
              : <>Registros importados: {Number(result.rows).toLocaleString('pt-BR')} medicamentos, {Number(result.active).toLocaleString('pt-BR')} com registro ativo.</>}
          </div>
        )}
        <div className="form-grid">
          <Field label="Arquivo (.xlsx da CMED ou .csv da ANVISA)" className="span-2">
            <input ref={inputRef} type="file" className="form-control" accept=".xlsx,.csv" onChange={(event) => { setFile(event.target.files?.[0] ?? null); setResult(null) }} />
          </Field>
          <Field label="ICMS da farmácia" hint="Ceará: 20%. Define qual coluna de preço é usada.">
            <select className="form-select" value={icmsRate} onChange={(event) => setIcmsRate(event.target.value)}>
              {['0', '12', '17', '17.5', '18', '19', '19.5', '20', '20.5', '21', '22', '22.5', '23'].map((rate) => <option key={rate} value={rate}>{rate.replace('.', ',')}%</option>)}
            </select>
          </Field>
        </div>
        <button type="button" className="btn btn-primary" onClick={() => void importFile()} disabled={!file || action.busy}>
          <Upload size={16} />{action.busy ? 'Importando… pode levar até um minuto' : 'Importar'}
        </button>
        <p className="small text-secondary mt-3 mb-0">
          Onde baixar: a lista de preços fica no portal da ANVISA, em Medicamentos → CMED → Listas de preços; os registros
          ficam no portal de dados abertos da ANVISA (conjunto “Medicamentos registrados no Brasil”).
        </p>
      </Card>
    </>
  )
}

export default ReferenceTables
