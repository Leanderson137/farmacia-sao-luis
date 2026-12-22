import { Carregando, Cartao, Indicador, MensagemDeErro, Tabela, Vazio } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { formatarDataHora, formatarDinheiro } from '@/comum/utils/formato'
import { motivosDePerda } from '@/comum/utils/rotulos'
import { relatoriosApi } from './api'
import type { Periodo } from './tipos'

export const RelatorioDePerdas = ({ range }: { range: Periodo }) => {
  const { data, loading, error } = useConsulta(() => relatoriosApi.perdas(range), [range.start, range.end])
  if (loading && !data) return <Carregando />
  if (!data) return <MensagemDeErro message={error} />
  return (
    <>
      <div className="stat-grid">
        {data.byReason.map((r) => <Indicador key={r.lossReason} label={motivosDePerda[r.lossReason ?? 'outro']} value={formatarDinheiro(r.value)} hint={`${r.quantity} unidade(s)`} tone="red" />)}
        {data.byReason.length === 0 && <Indicador label="Perdas" value={formatarDinheiro(0)} />}
      </div>
      <Cartao flush>
        {data.items.length === 0 ? <Vazio>Nenhuma perda no período.</Vazio> : (
          <Tabela>
            <thead><tr><th>Data</th><th>Produto</th><th>Lote</th><th>Motivo</th><th className="num">Qtd.</th><th className="num">Valor</th><th>Observação</th><th>Usuário</th></tr></thead>
            <tbody>
              {data.items.map((i, index) => (
                <tr key={index}><td className="muted">{formatarDataHora(i.movedAt)}</td><td>{i.productName}</td><td>{i.lotNumber}</td><td>{motivosDePerda[i.lossReason ?? 'outro']}</td><td className="num">{i.quantity}</td><td className="num">{formatarDinheiro(i.value)}</td><td className="muted">{i.reason ?? '—'}</td><td className="muted">{i.userName}</td></tr>
              ))}
            </tbody>
          </Tabela>
        )}
      </Cartao>
    </>
  )
}
