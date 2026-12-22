import { useState } from 'react'
import { Plus, Repeat, Search, X } from 'lucide-react'
import { Carregando, MensagemDeErro, Vazio } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { diasAte } from '@/comum/utils/datas'
import { formatarData, formatarDinheiro, formatarNumero } from '@/comum/utils/formato'
import { contasPagarApi } from '../api'
import { BaixaDeConta } from '../componentes/BaixaDeConta'
import { FiltroPorPrazo } from '../componentes/FiltroPorPrazo'
import { Vencimento } from '../componentes/Vencimento'
import { type Prazo, prazoDaConta, textoDoVencimento } from '../prazos'
import type { ContaFinanceiraResponse, ContaPagarResponse } from '../tipos'
import { AjusteDaConta } from './AjusteDaConta'

export const AbaContasPagar = ({ accounts, onChanged, onCreate }: { accounts: ContaFinanceiraResponse[]; onChanged: () => void; onCreate: () => void }) => {
  const [bucket, setBucket] = useState<Prazo>('open')
  const [search, setSearch] = useState('')
  const pending = useConsulta(() => contasPagarApi.listar({ status: 'pending' }))
  const closed = useConsulta(() => bucket === 'done' || bucket === 'cancelled' ? contasPagarApi.listar({ status: bucket === 'done' ? 'paid' : 'cancelled' }) : Promise.resolve([]), [bucket])
  const [paying, setPaying] = useState<ContaPagarResponse | null>(null)
  const [adjusting, setAdjusting] = useState<ContaPagarResponse | null>(null)
  const action = useAcao()

  const source = bucket === 'done' || bucket === 'cancelled' ? closed.data ?? [] : (pending.data ?? []).filter((r) => bucket === 'open' || prazoDaConta(r) === bucket)
  const term = search.trim().toLowerCase()
  const rows = [...source].filter((r) => !term || `${r.description} ${r.supplierName ?? ''} ${r.chartAccountName ?? ''}`.toLowerCase().includes(term))
    .sort((a, b) => bucket === 'done' ? b.dueDate.localeCompare(a.dueDate) : a.dueDate.localeCompare(b.dueDate))
  const total = rows.reduce((s, r) => s + (bucket === 'done' || bucket === 'cancelled' ? r.amount : r.openAmount), 0)
  const loading = bucket === 'done' || bucket === 'cancelled' ? closed.loading && !closed.data : pending.loading && !pending.data

  const cancel = async (row: ContaPagarResponse) => {
    const reason = window.prompt('Motivo do cancelamento:')
    if (!reason) return
    const result = await action.run(() => contasPagarApi.cancelar(row.id, reason))
    if (result) { void pending.reload(); onChanged() }
  }

  return (
    <>
      <FiltroPorPrazo value={bucket} onChange={setBucket} rows={pending.data ?? []}
        labels={{ late: 'Vencidas', today: 'Vencem hoje', week: 'Próximos 7 dias', later: 'Mais adiante', open: 'Todas em aberto', done: 'Pagas', cancelled: 'Canceladas' }} />
      <div className="stk-toolbar">
        <label className="stk-search">
          <Search size={17} strokeWidth={1.7} />
          <input value={search} onChange={(e) => setSearch(e.target.value)} placeholder="Buscar por descrição, fornecedor ou categoria" aria-label="Buscar conta" />
          {search && <button type="button" onClick={() => setSearch('')} aria-label="Limpar"><X size={15} /></button>}
        </label>
        <div className="stk-actions">
          <button type="button" className="stk-btn ghost" onClick={onCreate}><Plus size={16} />Nova despesa</button>
        </div>
      </div>
      <div className="stk-summary">
        <p><strong>{formatarNumero(rows.length)}</strong> {rows.length === 1 ? 'conta' : 'contas'}<span className="stk-sep" /><strong>{formatarDinheiro(total)}</strong> {bucket === 'done' ? 'pagos' : bucket === 'cancelled' ? 'cancelados' : 'em aberto'}</p>
      </div>
      <MensagemDeErro message={pending.error || closed.error || action.error} />
      <div className="stk-table">
        {loading ? <Carregando /> : rows.length === 0 ? <Vazio>{bucket === 'late' ? 'Nenhuma conta vencida.' : 'Nenhuma conta aqui.'}</Vazio> : rows.map((row) => {
          const open = ['open', 'partial'].includes(row.status)
          return (
            <div key={row.id} className="fin-row">
              <Vencimento value={row.dueDate} done={!open} />
              <span className="fin-row-main">
                <strong title={row.description}>
                  {row.description}
                  {row.recurringExpenseId && <em className="fin-tag"><Repeat size={11} />fixo</em>}
                  {row.estimated && open && <em className="fin-tag warn">valor estimado</em>}
                </strong>
                <small>
                  <span className={open && diasAte(row.dueDate) < 0 ? 'bad' : ''}>{open ? textoDoVencimento(row.dueDate) : row.status === 'cancelled' ? 'cancelada' : `paga · venceu em ${formatarData(row.dueDate)}`}</span>
                  {[row.chartAccountName, row.supplierName, row.documentNumber && `doc. ${row.documentNumber}`].filter(Boolean).map((t) => <span key={t}> · {t}</span>)}
                </small>
              </span>
              <span className="fin-row-amount">
                {formatarDinheiro(open ? row.openAmount : row.amount)}
                {row.status === 'partial' && <small>de {formatarDinheiro(row.amount)}</small>}
              </span>
              <span className="fin-row-actions">
                {row.estimated && row.status === 'open' && <button type="button" className="stk-btn small ghost" onClick={() => setAdjusting(row)}>Confirmar valor</button>}
                {open && <button type="button" className="stk-btn small primary" onClick={() => setPaying(row)}>Pagar</button>}
                {row.status === 'open' && !row.goodsReceiptId && !row.recurringExpenseId && <button type="button" className="stk-link danger" onClick={() => void cancel(row)}>Cancelar</button>}
                {row.status === 'open' && row.recurringExpenseId && !row.estimated && <button type="button" className="stk-link" onClick={() => setAdjusting(row)}>Ajustar</button>}
              </span>
            </div>
          )
        })}
      </div>
      {paying && <BaixaDeConta row={paying} kind="pay" accounts={accounts} onClose={() => setPaying(null)} onDone={() => { setPaying(null); void pending.reload(); onChanged() }} />}
      {adjusting && <AjusteDaConta row={adjusting} onClose={() => setAdjusting(null)} onDone={() => { setAdjusting(null); void pending.reload(); onChanged() }} />}
    </>
  )
}
