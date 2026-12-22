import { useState } from 'react'
import { BarraDeFiltros, Campo, Carregando, Cartao, MensagemDeErro, Selo, Tabela, Vazio } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { hoje, somarDias } from '@/comum/utils/datas'
import { formatarData, formatarDataHora, formatarDinheiro } from '@/comum/utils/formato'
import { notasApi } from '../api'
import { DetalheDaNota } from './DetalheDaNota'

export const AbaNotas = () => {
  const [range, setRange] = useState({ start: somarDias(hoje(), -60), end: hoje() })
  const { data, loading, error, reload } = useConsulta(() => notasApi.listar(range), [range.start, range.end])
  const [selected, setSelected] = useState<string | null>(null)
  return (
    <>
      <BarraDeFiltros>
        <Campo label="Emissão de"><input type="date" className="form-control" value={range.start} onChange={(e) => setRange({ ...range, start: e.target.value })} /></Campo>
        <Campo label="Até"><input type="date" className="form-control" value={range.end} onChange={(e) => setRange({ ...range, end: e.target.value })} /></Campo>
      </BarraDeFiltros>
      <MensagemDeErro message={error} />
      <Cartao flush>
        {loading && !data ? <Carregando /> : (data ?? []).length === 0 ? <Vazio>Nenhuma nota lançada no período.</Vazio> : (
          <Tabela>
            <thead><tr><th>Entrada</th><th>Nota</th><th>Fornecedor</th><th>Emissão</th><th>Lançada em</th><th className="num">Total</th><th /></tr></thead>
            <tbody>
              {(data ?? []).map((row) => (
                <tr key={row.id} className="clickable" onClick={() => setSelected(row.id)}>
                  <td>#{row.receiptNumber}</td>
                  <td className="fw-medium">NF {row.invoiceNumber}{row.invoiceSeries && `/${row.invoiceSeries}`}{row.orderNumber && <div className="muted">Pedido #{row.orderNumber}</div>}</td>
                  <td>{row.supplierName}</td>
                  <td>{formatarData(row.issueDate)}</td>
                  <td className="muted">{formatarDataHora(row.receivedAt)}</td>
                  <td className="num">{formatarDinheiro(row.total)}</td>
                  <td>{row.status === 'cancelled' && <Selo tone="red">Estornada</Selo>}</td>
                </tr>
              ))}
            </tbody>
          </Tabela>
        )}
      </Cartao>
      {selected && <DetalheDaNota id={selected} onClose={() => setSelected(null)} onChanged={() => void reload()} />}
    </>
  )
}
