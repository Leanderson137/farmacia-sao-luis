import { useState } from 'react'
import { Check, Plus } from 'lucide-react'
import { Carregando, MensagemDeErro, Vazio } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { diasAte } from '@/comum/utils/datas'
import { formatarDinheiro, formatarNumero } from '@/comum/utils/formato'
import { formasDePagamento } from '@/comum/utils/rotulos'
import { contasReceberApi } from '../api'
import { BaixaDeConta } from '../componentes/BaixaDeConta'
import { FiltroPorPrazo } from '../componentes/FiltroPorPrazo'
import { Vencimento } from '../componentes/Vencimento'
import { type Prazo, prazoDaConta, textoDoRecebimento } from '../prazos'
import type { ContaFinanceiraResponse, ContaReceberResponse, PlanoDeContasResponse } from '../tipos'
import { NovaContaReceber } from './NovaContaReceber'

/** Contas a receber: vendas em Pix e cartão a caminho do banco e outros valores, com baixa uma a uma ou em lote. */
export const AbaContasReceber = ({ accounts, chart, onChanged }: { accounts: ContaFinanceiraResponse[]; chart: PlanoDeContasResponse[]; onChanged: () => void }) => {
  const [bucket, setBucket] = useState<Prazo>('open')
  const [method, setMethod] = useState('')
  const pending = useConsulta(() => contasReceberApi.listar({ status: 'pending' }))
  const closed = useConsulta(() => bucket === 'done' || bucket === 'cancelled' ? contasReceberApi.listar({ status: bucket === 'done' ? 'received' : 'cancelled' }) : Promise.resolve([]), [bucket])
  const [receiving, setReceiving] = useState<ContaReceberResponse | null>(null)
  const [selected, setSelected] = useState<Record<string, boolean>>({})
  const [batchAccount, setBatchAccount] = useState('')
  const [creating, setCreating] = useState(false)
  const action = useAcao()

  const isClosed = bucket === 'done' || bucket === 'cancelled'
  const rows = (isClosed ? closed.data ?? [] : (pending.data ?? []).filter((r) => bucket === 'open' || prazoDaConta(r) === bucket))
    .filter((r) => !method || r.method === method)
    .sort((a, b) => isClosed ? b.dueDate.localeCompare(a.dueDate) : a.dueDate.localeCompare(b.dueDate))
  const chosen = rows.filter((r) => selected[r.id])
  const allChosen = !isClosed && rows.length > 0 && chosen.length === rows.length
  const totals = rows.reduce((acc, r) => ({ gross: acc.gross + r.grossAmount, fee: acc.fee + r.feeAmount, net: acc.net + (isClosed ? r.amount : r.openAmount) }), { gross: 0, fee: 0, net: 0 })

  const receiveBatch = async () => {
    const result = await action.run(() => contasReceberApi.receberVarias({ ids: chosen.map((r) => r.id), accountId: batchAccount || accounts.find((a) => a.systemKey === 'main_bank')?.id }))
    if (result) { setSelected({}); void pending.reload(); onChanged() }
  }

  return (
    <>
      <FiltroPorPrazo value={bucket} onChange={(b) => { setBucket(b); setSelected({}) }} rows={pending.data ?? []}
        labels={{ late: 'Atrasadas', today: 'Caem hoje', week: 'Próximos 7 dias', later: 'Mais adiante', open: 'Todas em aberto', done: 'Recebidas', cancelled: 'Canceladas' }} />
      <div className="stk-toolbar">
        <div className="stk-segment" role="radiogroup" aria-label="Forma de pagamento">
          {[['', 'Todas'], ['pix', 'Pix'], ['debito', 'Débito'], ['credito', 'Crédito'], ['outro', 'Outras']].map(([value, label]) => (
            <button key={value} type="button" role="radio" aria-checked={method === value} className={method === value ? 'active' : ''} onClick={() => setMethod(value)}>{label}</button>
          ))}
        </div>
        <div className="stk-actions">
          <button type="button" className="stk-btn ghost" onClick={() => setCreating(true)}><Plus size={16} />Nova conta a receber</button>
        </div>
      </div>
      <p className="fin-note">As vendas em Pix e cartão entram aqui já com a taxa da maquininha e o dia previsto do repasse. Quando o dinheiro cair no banco, selecione e dê baixa de uma vez.</p>
      <div className="stk-summary">
        <p>
          <strong>{formatarNumero(rows.length)}</strong> {rows.length === 1 ? 'lançamento' : 'lançamentos'}
          <span className="stk-sep" />bruto <strong>{formatarDinheiro(totals.gross)}</strong>
          <span className="stk-sep" />taxas <strong>{formatarDinheiro(totals.fee)}</strong>
          <span className="stk-sep" />líquido <strong>{formatarDinheiro(totals.net)}</strong>
        </p>
      </div>
      <MensagemDeErro message={pending.error || closed.error || action.error} />
      {chosen.length > 0 && (
        <div className="fin-batch">
          <span><strong>{chosen.length}</strong> selecionado(s) · líquido <strong>{formatarDinheiro(chosen.reduce((s, r) => s + r.openAmount, 0))}</strong></span>
          <label>Caiu na conta
            <select value={batchAccount} onChange={(e) => setBatchAccount(e.target.value)}>
              {accounts.filter((a) => a.systemKey !== 'store_cash').map((a) => <option key={a.id} value={a.systemKey === 'main_bank' ? '' : a.id}>{a.name}</option>)}
            </select>
          </label>
          <button type="button" className="stk-btn small primary" onClick={() => void receiveBatch()} disabled={action.busy}><Check size={15} />Dar baixa</button>
          <button type="button" className="stk-link" onClick={() => setSelected({})}>Limpar seleção</button>
        </div>
      )}
      <div className="stk-table">
        {!isClosed && rows.length > 0 && (
          <label className="fin-select-all">
            <input type="checkbox" className="form-check-input" checked={allChosen} onChange={(e) => setSelected(e.target.checked ? Object.fromEntries(rows.map((r) => [r.id, true])) : {})} />
            Selecionar todos desta lista
          </label>
        )}
        {(isClosed ? closed.loading && !closed.data : pending.loading && !pending.data) ? <Carregando /> : rows.length === 0 ? <Vazio>Nada a receber aqui.</Vazio> : rows.map((row) => {
          const open = ['open', 'partial'].includes(row.status)
          return (
            <div key={row.id} className={`fin-row has-check${selected[row.id] ? ' picked' : ''}`}>
              <span className="fin-check">{open && <input type="checkbox" className="form-check-input" checked={Boolean(selected[row.id])} onChange={(e) => setSelected({ ...selected, [row.id]: e.target.checked })} aria-label="Selecionar" />}</span>
              <Vencimento value={row.dueDate} done={!open} />
              <span className="fin-row-main">
                <strong>{row.description}</strong>
                <small>
                  {row.method && <span className={`fin-method m-${row.method}`}>{formasDePagamento[row.method]}</span>}
                  <span className={open && diasAte(row.dueDate) < 0 ? 'bad' : ''}>{open ? textoDoRecebimento(row.dueDate) : row.status === 'cancelled' ? 'cancelado' : 'recebido'}</span>
                  {row.customerName && <span> · {row.customerName}</span>}
                </small>
              </span>
              <span className="fin-row-amount">
                {formatarDinheiro(open ? row.openAmount : row.amount)}
                <small>{row.feeAmount > 0 ? `bruto ${formatarDinheiro(row.grossAmount)} − taxa ${formatarDinheiro(row.feeAmount)}` : 'sem taxa'}</small>
              </span>
              <span className="fin-row-actions">{open && <button type="button" className="stk-btn small ghost" onClick={() => setReceiving(row)}>Receber</button>}</span>
            </div>
          )
        })}
      </div>
      {receiving && <BaixaDeConta row={receiving} kind="receive" accounts={accounts} onClose={() => setReceiving(null)} onDone={() => { setReceiving(null); void pending.reload(); onChanged() }} />}
      {creating && <NovaContaReceber chart={chart} onClose={() => setCreating(false)} onSaved={() => { setCreating(false); void pending.reload(); onChanged() }} />}
    </>
  )
}
