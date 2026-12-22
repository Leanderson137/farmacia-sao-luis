import { useState } from 'react'
import { Plus } from 'lucide-react'
import { Carregando, Cartao, MensagemDeErro, Selo, Tabela, Vazio } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { formatarData } from '@/comum/utils/formato'
import { campanhasApi } from '../api'
import type { CampanhaResponse } from '../tipos'
import { situacaoDaCampanha } from './dados'
import { FormularioDaCampanha } from './FormularioDaCampanha'

/** Campanhas: desconto automático por produto ou categoria, aplicado no PDV durante o período. */
export const AbaCampanhas = () => {
  const { data, loading, error, reload } = useConsulta(() => campanhasApi.listar())
  const [editing, setEditing] = useState<CampanhaResponse | 'nova' | null>(null)
  const campaigns = data ?? []

  return (
    <>
      <div className="section-bar">
        <p>O desconto entra sozinho no PDV durante o período. Se duas campanhas valem para o mesmo produto, vale a de maior percentual.</p>
        <button type="button" className="btn btn-primary" onClick={() => setEditing('nova')}><Plus size={16} />Nova campanha</button>
      </div>
      <MensagemDeErro message={error} />
      <Cartao flush>
        {!data ? loading && <Carregando /> : campaigns.length === 0 ? <Vazio>Nenhuma campanha cadastrada.</Vazio> : (
          <Tabela>
            <thead><tr><th>Campanha</th><th>Aplica em</th><th className="num">Desconto</th><th>Período</th><th>Situação</th></tr></thead>
            <tbody>
              {campaigns.map((campaign) => {
                const { tone, label } = situacaoDaCampanha(campaign)
                return (
                  <tr key={campaign.id} className="clickable" onClick={() => setEditing(campaign)}>
                    <td className="fw-medium">{campaign.name}</td>
                    <td>{campaign.productName ?? campaign.categoryName}</td>
                    <td className="num">{campaign.discountPercent}%</td>
                    <td className="muted">{formatarData(campaign.startsAt)} a {formatarData(campaign.endsAt)}</td>
                    <td><Selo tone={tone}>{label}</Selo></td>
                  </tr>
                )
              })}
            </tbody>
          </Tabela>
        )}
      </Cartao>
      {editing && (
        <FormularioDaCampanha campaign={editing === 'nova' ? null : editing}
          onClose={() => setEditing(null)} onSaved={() => { setEditing(null); void reload() }} />
      )}
    </>
  )
}
