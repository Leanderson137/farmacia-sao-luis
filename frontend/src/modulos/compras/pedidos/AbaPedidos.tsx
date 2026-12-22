import { useState } from 'react'
import { BarraDeFiltros, Campo, Carregando, Cartao, MensagemDeErro, Selo, Tabela, Vazio } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { formatarData, formatarDataHora, formatarDinheiro } from '@/comum/utils/formato'
import { pedidosApi } from '../api'
import type { PedidoCompraDetalheResponse } from '../tipos'
import { DetalheDoPedido } from './DetalheDoPedido'
import { situacoesDoPedido } from './situacoes'

export const AbaPedidos = ({ onEdit, onReceive }: { onEdit: (order: PedidoCompraDetalheResponse) => void; onReceive: (order: PedidoCompraDetalheResponse) => void }) => {
  const [status, setStatus] = useState('')
  const { data, loading, error, reload } = useConsulta(() => pedidosApi.listar({ status }), [status])
  const [selected, setSelected] = useState<string | null>(null)
  return (
    <>
      <BarraDeFiltros>
        <Campo label="Situação">
          <select className="form-select" value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">Todas</option>
            {Object.entries(situacoesDoPedido).map(([value, s]) => <option key={value} value={value}>{s.label}</option>)}
          </select>
        </Campo>
      </BarraDeFiltros>
      <MensagemDeErro message={error} />
      <Cartao flush>
        {loading && !data ? <Carregando /> : (data ?? []).length === 0 ? <Vazio>Nenhum pedido.</Vazio> : (
          <Tabela>
            <thead><tr><th>Pedido</th><th>Fornecedor</th><th>Situação</th><th>Previsão</th><th className="num">Itens</th><th className="num">Total</th><th>Criado</th></tr></thead>
            <tbody>
              {(data ?? []).map((row) => (
                <tr key={row.id} className="clickable" onClick={() => setSelected(row.id)}>
                  <td className="fw-medium">#{row.orderNumber}</td><td>{row.supplierName}</td>
                  <td><Selo tone={situacoesDoPedido[row.status].tone}>{situacoesDoPedido[row.status].label}</Selo></td>
                  <td>{formatarData(row.expectedDate)}</td><td className="num">{row.itemCount}</td><td className="num">{formatarDinheiro(row.total)}</td>
                  <td className="muted">{formatarDataHora(row.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </Tabela>
        )}
      </Cartao>
      {selected && <DetalheDoPedido id={selected} onClose={() => setSelected(null)} onChanged={() => void reload()}
        onEdit={(order) => { setSelected(null); onEdit(order) }} onReceive={(order) => { setSelected(null); onReceive(order) }} />}
    </>
  )
}
