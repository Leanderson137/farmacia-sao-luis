import { ReactNode, useMemo, useState } from 'react'
import { ArrowDownLeft, ArrowLeftRight, ArrowUpRight, Check, Download, Pause, Pencil, Play, Plus, Repeat, Search, Trash2, Wallet, X } from 'lucide-react'
import Layout from '@/components/Layout'
import { Empty, ErrorMessage, Field, Loading, Modal, PageHeader, Tabs } from '@/components/ui'
import { useAction, useApi } from '@/hooks/useApi'
import { downloadCsv, financeApi, suppliersApi, type Row } from '@/services/adminApi'
import { addDays, date, firstDayOfMonth, money, number, paymentLabels, parseDecimal, today } from '@/utils/format'
import { daysUntil } from '@/screens/estoque/Products'
import '@/screens/estoque/Estoque.css'
import '@/screens/financeiro/Financeiro.css'

type TabKey = 'overview' | 'payables' | 'fixed' | 'receivables' | 'accounts' | 'cashflow' | 'dre' | 'settings'

/* ---------- Peças visuais ---------- */

/** Valor em destaque: "R$" pequeno e centavos menores, como no caixa. */
const Big = ({ value, tone, className = '' }: { value: number; tone?: 'in' | 'out' | 'auto'; className?: string }) => {
  const [int, dec] = money(Math.abs(value)).replace(/^-?R\$\s?/, '').split(',')
  const toneClass = tone === 'auto' ? (value < 0 ? 'out' : 'in') : tone ?? ''
  return (
    <span className={`fin-big ${toneClass} ${className}`}>
      <span className="fin-big-cur">{value < 0 ? '−R$' : 'R$'}</span>{int}<span className="fin-big-dec">,{dec}</span>
    </span>
  )
}

const monthShort = (iso: string): string => new Date(`${iso.slice(0, 10)}T12:00:00`).toLocaleDateString('pt-BR', { month: 'short' }).replace('.', '')

/** Data de vencimento como um "calendário" pequeno: vermelho se venceu, amarelo se é hoje. */
const DueDate = ({ value, done = false }: { value: string; done?: boolean }) => {
  const days = daysUntil(value)
  const tone = done ? 'done' : days < 0 ? 'late' : days === 0 ? 'today' : days <= 7 ? 'soon' : ''
  return (
    <span className={`fin-due ${tone}`}>
      <strong>{value.slice(8, 10)}</strong>
      <small>{monthShort(value)}</small>
    </span>
  )
}

const dueText = (value: string): string => {
  const days = daysUntil(value)
  if (days < -1) return `venceu há ${-days} dias`
  if (days === -1) return 'venceu ontem'
  if (days === 0) return 'vence hoje'
  if (days === 1) return 'vence amanhã'
  return `vence em ${days} dias`
}

const fallText = (value: string): string => {
  const days = daysUntil(value)
  if (days < 0) return 'atrasado'
  if (days === 0) return 'cai hoje'
  if (days === 1) return 'cai amanhã'
  return `cai em ${days} dias`
}

const kindLabel: Record<string, string> = { cash: 'Dinheiro no caixa', bank: 'Banco', acquirer: 'Maquininha e Pix a receber' }

/* ---------- Página ---------- */

const Finance = () => {
  const [tab, setTab] = useState<TabKey>('overview')
  const accounts = useApi(() => financeApi.accounts())
  const chart = useApi(() => financeApi.chart())
  const [version, setVersion] = useState(0)
  // Depois de pagar ou receber, atualiza os saldos; a visão geral (e um lançamento novo) recarrega a aba inteira.
  const refresh = (remount = tab === 'overview') => { if (remount) setVersion((v) => v + 1); void accounts.reload() }
  const [creatingPayable, setCreatingPayable] = useState(false)

  return (
    <Layout>
      <PageHeader title="Financeiro" actions={
        <button type="button" className="stk-btn primary" onClick={() => setCreatingPayable(true)}><Plus size={16} />Nova despesa</button>
      } />
      <Tabs value={tab} onChange={setTab} items={[
        { value: 'overview', label: 'Visão geral' }, { value: 'payables', label: 'A pagar' }, { value: 'fixed', label: 'Gastos fixos' }, { value: 'receivables', label: 'A receber' },
        { value: 'accounts', label: 'Contas e extrato' }, { value: 'cashflow', label: 'Fluxo de caixa' },
        { value: 'dre', label: 'Resultado (DRE)' }, { value: 'settings', label: 'Taxas e categorias' }
      ]} />
      <div className="stk fin" key={version}>
        {tab === 'overview' && <OverviewTab accounts={accounts.data ?? []} go={setTab} onChanged={() => refresh(true)} />}
        {tab === 'payables' && <PayablesTab accounts={accounts.data ?? []} onChanged={() => refresh(false)} onCreate={() => setCreatingPayable(true)} />}
        {tab === 'fixed' && <FixedTab chart={chart.data ?? []} />}
        {tab === 'receivables' && <ReceivablesTab accounts={accounts.data ?? []} chart={chart.data ?? []} onChanged={() => refresh(false)} />}
        {tab === 'accounts' && <AccountsTab accounts={accounts.data ?? []} chart={chart.data ?? []} onChanged={() => refresh(false)} />}
        {tab === 'cashflow' && <CashFlowTab />}
        {tab === 'dre' && <DreTab />}
        {tab === 'settings' && <SettingsTab chart={chart.data ?? []} reloadChart={() => void chart.reload()} />}
      </div>
      {creatingPayable && (
        <PayableForm chart={chart.data ?? []} onClose={() => setCreatingPayable(false)} onSaved={() => { setCreatingPayable(false); setTab('payables'); refresh(true) }} />
      )}
    </Layout>
  )
}

/* ---------- Modais ---------- */

const SettleModal = ({ row, kind, accounts, onClose, onDone }: { row: Row; kind: 'pay' | 'receive'; accounts: Row[]; onClose: () => void; onDone: () => void }) => {
  const defaultAccount = accounts.find((a) => a.systemKey === 'main_bank')?.id ?? accounts[0]?.id ?? ''
  const [form, setForm] = useState({ accountId: defaultAccount, amount: String(row.openAmount).replace('.', ','), date: today() })
  const action = useAction()
  const submit = async () => {
    const payload = { accountId: form.accountId, amount: parseDecimal(form.amount), [kind === 'pay' ? 'paidAt' : 'receivedAt']: form.date }
    const result = await action.run(() => kind === 'pay' ? financeApi.payPayable(row.id, payload) : financeApi.receive(row.id, payload))
    if (result) onDone()
  }
  return (
    <Modal open title={kind === 'pay' ? 'Registrar pagamento' : 'Registrar recebimento'} onClose={onClose} size="sm" footer={<>
      <button type="button" className="stk-btn ghost" onClick={onClose}>Cancelar</button>
      <button type="button" className="stk-btn primary" onClick={() => void submit()} disabled={action.busy}><Check size={16} />{kind === 'pay' ? 'Confirmar pagamento' : 'Confirmar recebimento'}</button>
    </>}>
      <div className="fin-settle-head">
        <strong>{row.description}</strong>
        <span>{dueText(row.dueDate)} · em aberto {money(row.openAmount)}</span>
      </div>
      <ErrorMessage message={action.error} />
      <Field label={kind === 'pay' ? 'Pago com a conta' : 'Recebido na conta'}>
        <select className="form-select" value={form.accountId} onChange={(e) => setForm({ ...form, accountId: e.target.value })}>
          {accounts.map((a) => <option key={a.id} value={a.id}>{a.name} ({money(a.balance)})</option>)}
        </select>
      </Field>
      <Field label="Valor (R$)" hint="Para pagar só uma parte, informe um valor menor."><input className="form-control" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} inputMode="decimal" /></Field>
      <Field label="Data"><input type="date" className="form-control" value={form.date} onChange={(e) => setForm({ ...form, date: e.target.value })} /></Field>
    </Modal>
  )
}

const PayableForm = ({ chart, onClose, onSaved }: { chart: Row[]; onClose: () => void; onSaved: () => void }) => {
  const suppliers = useApi(() => suppliersApi.list())
  const expenseAccounts = chart.filter((c) => c.kind === 'expense' && !['transfer', 'cash_difference', 'sale_refund'].includes(c.systemKey))
  const [form, setForm] = useState({ description: '', chartAccountId: '', supplierId: '', amount: '', dueDate: today(), competenceDate: '', installments: '1', documentNumber: '' })
  const action = useAction()
  const create = async () => {
    if (!form.chartAccountId) { action.setError('Escolha a categoria.'); return }
    const result = await action.run(() => financeApi.createPayable({
      ...form, supplierId: form.supplierId || undefined,
      amount: parseDecimal(form.amount), competenceDate: form.competenceDate || undefined, installments: Number(form.installments)
    }))
    if (result) onSaved()
  }
  return (
    <Modal open title="Nova despesa" onClose={onClose} footer={<>
      <button type="button" className="stk-btn ghost" onClick={onClose}>Cancelar</button>
      <button type="button" className="stk-btn primary" onClick={() => void create()} disabled={action.busy}>Salvar despesa</button>
    </>}>
      <ErrorMessage message={action.error} />
      <div className="form-grid">
        <Field label="Descrição *" className="span-all"><input className="form-control" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder="Aluguel de dezembro, energia, contador..." autoFocus /></Field>
        <Field label="Categoria *">
          <select className="form-select" value={form.chartAccountId} onChange={(e) => setForm({ ...form, chartAccountId: e.target.value })}>
            <option value="" disabled>Escolha</option>
            {expenseAccounts.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </Field>
        <Field label="Fornecedor">
          <select className="form-select" value={form.supplierId} onChange={(e) => setForm({ ...form, supplierId: e.target.value })}>
            <option value="">Nenhum</option>
            {(suppliers.data ?? []).map((s) => <option key={s.id} value={s.id}>{s.tradeName || s.legalName}</option>)}
          </select>
        </Field>
        <Field label="Valor total (R$) *"><input className="form-control" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} inputMode="decimal" /></Field>
        <Field label="Parcelas"><select className="form-select" value={form.installments} onChange={(e) => setForm({ ...form, installments: e.target.value })}>{Array.from({ length: 12 }, (_, i) => <option key={i + 1} value={i + 1}>{i === 0 ? 'À vista' : `${i + 1}x mensais`}</option>)}</select></Field>
        <Field label="Vencimento *"><input type="date" className="form-control" value={form.dueDate} onChange={(e) => setForm({ ...form, dueDate: e.target.value })} /></Field>
        <Field label="Mês de referência" hint="Mês a que a despesa pertence no resultado. Se ficar vazio, usa o vencimento."><input type="date" className="form-control" value={form.competenceDate} onChange={(e) => setForm({ ...form, competenceDate: e.target.value })} /></Field>
        <Field label="Nº do documento"><input className="form-control" value={form.documentNumber} onChange={(e) => setForm({ ...form, documentNumber: e.target.value })} /></Field>
      </div>
      <p className="fin-note mb-0">Se a despesa se repete todo mês (aluguel, luz, salário), cadastre em "Gastos fixos": a conta de cada mês é criada sozinha.</p>
    </Modal>
  )
}

/* ---------- Gráfico do saldo previsto ---------- */

/** Linha do saldo dia a dia; embaixo, barrinhas de entradas (azul) e saídas (vermelho). */
const FlowChart = ({ days }: { days: Row[] }) => {
  const W = 760
  const H = 230
  const top = 16
  const lineH = 140
  const barsTop = 178
  const barsH = 40
  if (!days.length) return null
  const balances = days.map((d) => d.projectedBalance as number)
  const min = Math.min(0, ...balances)
  const max = Math.max(...balances, 1)
  const step = W / Math.max(days.length - 1, 1)
  const y = (v: number) => top + lineH - ((v - min) / (max - min || 1)) * lineH
  const points = days.map((d, i) => `${(i * step).toFixed(1)},${y(d.projectedBalance).toFixed(1)}`)
  const flows = days.map((d) => ({ in: d.realizedIn + d.expectedIn, out: d.realizedOut + d.expectedOut }))
  const flowMax = Math.max(1, ...flows.map((f) => Math.max(f.in, f.out)))
  const todayIndex = days.findIndex((d) => d.day === today())
  const zeroY = y(0)
  const barW = Math.max(2, Math.min(10, step * 0.32))
  const labelEvery = Math.max(1, Math.round(days.length / 6))
  return (
    <svg className="fin-chart" viewBox={`-8 0 ${W + 16} ${H}`} preserveAspectRatio="none" role="img" aria-label="Saldo previsto dia a dia">
      <defs>
        <linearGradient id="fin-area" x1="0" x2="0" y1="0" y2="1">
          <stop offset="0%" stopColor="var(--blue)" stopOpacity="0.16" />
          <stop offset="100%" stopColor="var(--blue)" stopOpacity="0" />
        </linearGradient>
      </defs>
      {min < 0 && <line x1={0} x2={W} y1={zeroY} y2={zeroY} className="fin-chart-zero" />}
      <polygon points={`0,${top + lineH} ${points.join(' ')} ${W},${top + lineH}`} fill="url(#fin-area)" />
      <polyline points={points.join(' ')} className="fin-chart-line" />
      {todayIndex >= 0 && <line x1={todayIndex * step} x2={todayIndex * step} y1={top - 6} y2={barsTop + barsH} className="fin-chart-today" />}
      <line x1={0} x2={W} y1={barsTop + barsH / 2} y2={barsTop + barsH / 2} className="fin-chart-axis" />
      {flows.map((f, i) => (
        <g key={days[i].day}>
          <title>{`${date(days[i].day)} · entra ${money(f.in)} · sai ${money(f.out)} · saldo ${money(days[i].projectedBalance)}`}</title>
          {f.in > 0 && <rect x={i * step - barW / 2} y={barsTop + barsH / 2 - (f.in / flowMax) * (barsH / 2)} width={barW} height={(f.in / flowMax) * (barsH / 2)} rx={1.5} className="fin-chart-in" />}
          {f.out > 0 && <rect x={i * step - barW / 2} y={barsTop + barsH / 2} width={barW} height={(f.out / flowMax) * (barsH / 2)} rx={1.5} className="fin-chart-out" />}
          <rect x={i * step - step / 2} y={0} width={step} height={H} fill="transparent" />
        </g>
      ))}
      {days.map((d, i) => ((i % labelEvery === 0 && days.length - 1 - i >= labelEvery / 2) || i === days.length - 1) && (
        <text key={`l${d.day}`} x={i * step} y={H - 2} className="fin-chart-label" textAnchor={i === 0 ? 'start' : i === days.length - 1 ? 'end' : 'middle'}>
          {d.day === today() ? 'hoje' : `${d.day.slice(8, 10)}/${d.day.slice(5, 7)}`}
        </text>
      ))}
    </svg>
  )
}

/* ---------- Visão geral ---------- */

const OverviewTab = ({ accounts, go, onChanged }: { accounts: Row[]; go: (tab: TabKey) => void; onChanged: () => void }) => {
  const horizon = addDays(today(), 30)
  const payables = useApi(() => financeApi.payables({ status: 'pending' }))
  const receivables = useApi(() => financeApi.receivables({ status: 'pending' }))
  const flow = useApi(() => financeApi.cashFlow({ start: today(), end: horizon }))
  const dre = useApi(() => financeApi.dre({ start: firstDayOfMonth(), end: today() }))
  const [paying, setPaying] = useState<Row | null>(null)

  const available = accounts.filter((a) => a.kind !== 'acquirer').reduce((sum, a) => sum + a.balance, 0)
  const pay = payables.data ?? []
  const rec = receivables.data ?? []
  const payTotal = pay.reduce((s, r) => s + r.openAmount, 0)
  const payLate = pay.filter((r) => daysUntil(r.dueDate) < 0).reduce((s, r) => s + r.openAmount, 0)
  const recTotal = rec.reduce((s, r) => s + r.openAmount, 0)
  const recLate = rec.filter((r) => daysUntil(r.dueDate) < 0).reduce((s, r) => s + r.openAmount, 0)
  const result = dre.data?.lines?.find((l: Row) => l.key === 'resultado')?.value ?? 0
  const revenue = dre.data?.lines?.find((l: Row) => l.key === 'receita_bruta')?.value ?? 0

  const days: Row[] = flow.data?.days ?? []
  const lowest = days.reduce<Row | null>((lo, d) => (!lo || d.projectedBalance < lo.projectedBalance ? d : lo), null)
  const endBalance = days.at(-1)?.projectedBalance ?? available

  // Recebimentos agrupados por dia e forma (são muitas vendas pequenas de cartão e Pix).
  const recGroups = useMemo(() => {
    const map = new Map<string, { dueDate: string; method: string; count: number; total: number }>()
    for (const r of rec) {
      const key = `${r.dueDate}|${r.method ?? 'outro'}`
      const g = map.get(key) ?? { dueDate: r.dueDate, method: r.method ?? 'outro', count: 0, total: 0 }
      g.count += 1; g.total += r.openAmount
      map.set(key, g)
    }
    return [...map.values()].sort((a, b) => a.dueDate.localeCompare(b.dueDate))
  }, [rec])

  const nextPayables = [...pay].sort((a, b) => a.dueDate.localeCompare(b.dueDate)).slice(0, 6)

  return (
    <>
      <section className="fin-summary">
        <div>
          <span className="fin-label">Disponível agora</span>
          <Big value={available} />
          <small>{accounts.filter((a) => a.kind !== 'acquirer').map((a) => `${a.name} ${money(a.balance)}`).join(' · ') || 'Nenhuma conta'}</small>
        </div>
        <div>
          <span className="fin-label">A receber</span>
          <Big value={recTotal} tone="in" />
          <small className={recLate > 0 ? 'bad' : ''}>{recLate > 0 ? `${money(recLate)} atrasado` : `${number(rec.length)} lançamentos de cartão, Pix e outros`}</small>
        </div>
        <div>
          <span className="fin-label">A pagar</span>
          <Big value={payTotal} tone="out" />
          <small className={payLate > 0 ? 'bad' : ''}>{payLate > 0 ? `${money(payLate)} vencido` : 'Nada vencido'}</small>
        </div>
        <div>
          <span className="fin-label">Resultado do mês</span>
          <Big value={result} tone="auto" />
          <small>{revenue > 0 ? `Vendas de ${money(revenue)} · margem bruta ${number(dre.data?.indicators?.grossMarginPercent ?? 0, 1)}%` : 'Sem vendas no mês ainda'}</small>
        </div>
      </section>

      <section className="fin-card">
        <header className="fin-card-head">
          <div>
            <h3>Saldo previsto para os próximos 30 dias</h3>
            <p>O que já está nas contas, mais o que vai entrar e sair conforme os vencimentos.</p>
          </div>
          <div className="fin-legend">
            <span><i className="l-line" />Saldo</span><span><i className="l-in" />Entradas</span><span><i className="l-out" />Saídas</span>
          </div>
        </header>
        {flow.loading && !flow.data ? <Loading /> : <FlowChart days={days} />}
        <div className="fin-chart-facts">
          <p>Em 30 dias: <strong className={endBalance < 0 ? 'bad' : ''}>{money(endBalance)}</strong></p>
          {lowest && <p>Menor saldo: <strong className={lowest.projectedBalance < 0 ? 'bad' : ''}>{money(lowest.projectedBalance)}</strong> em {date(lowest.day)}</p>}
          {lowest && lowest.projectedBalance < 0 && <p className="bad">O saldo fica negativo. Antecipe recebimentos ou renegocie vencimentos.</p>}
        </div>
      </section>

      <div className="fin-two">
        <section className="fin-card">
          <header className="fin-card-head">
            <h3>Próximos pagamentos</h3>
            <button type="button" className="stk-link" onClick={() => go('payables')}>Ver todas</button>
          </header>
          {payables.loading && !payables.data ? <Loading /> : nextPayables.length === 0 ? <Empty>Nenhuma conta em aberto.</Empty> : (
            <ul className="fin-agenda">
              {nextPayables.map((row) => (
                <li key={row.id}>
                  <DueDate value={row.dueDate} />
                  <span className="fin-agenda-main">
                    <strong title={row.description}>{row.description}{row.estimated && <em className="fin-tag warn">estimado</em>}</strong>
                    <small className={daysUntil(row.dueDate) < 0 ? 'bad' : ''}>{dueText(row.dueDate)} · {row.recurringExpenseId ? 'gasto fixo' : row.chartAccountName}</small>
                  </span>
                  <span className="fin-agenda-amount">{money(row.openAmount)}</span>
                  <button type="button" className="stk-btn small ghost" onClick={() => setPaying(row)}>Pagar</button>
                </li>
              ))}
            </ul>
          )}
        </section>
        <section className="fin-card">
          <header className="fin-card-head">
            <h3>Próximos recebimentos</h3>
            <button type="button" className="stk-link" onClick={() => go('receivables')}>Ver todos</button>
          </header>
          {receivables.loading && !receivables.data ? <Loading /> : recGroups.length === 0 ? <Empty>Nada a receber.</Empty> : (
            <ul className="fin-agenda">
              {recGroups.slice(0, 6).map((g) => (
                <li key={`${g.dueDate}${g.method}`}>
                  <DueDate value={g.dueDate} />
                  <span className="fin-agenda-main">
                    <strong>{paymentLabels[g.method] ?? 'Outro'}</strong>
                    <small className={daysUntil(g.dueDate) < 0 ? 'bad' : ''}>{g.count} {g.count === 1 ? 'lançamento' : 'lançamentos'} · {fallText(g.dueDate)}</small>
                  </span>
                  <span className="fin-agenda-amount in">{money(g.total)}</span>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>
      {paying && <SettleModal row={paying} kind="pay" accounts={accounts} onClose={() => setPaying(null)} onDone={() => { setPaying(null); onChanged() }} />}
    </>
  )
}

/* ---------- A pagar / A receber ---------- */

type Bucket = 'late' | 'today' | 'week' | 'later' | 'open' | 'done' | 'cancelled'
const bucketOf = (row: Row): Bucket => {
  const days = daysUntil(row.dueDate)
  return days < 0 ? 'late' : days === 0 ? 'today' : days <= 7 ? 'week' : 'later'
}

const BucketPills = ({ value, onChange, rows, labels }: {
  value: Bucket; onChange: (b: Bucket) => void; rows: Row[]; labels: Record<Bucket, string>
}) => {
  const count = (b: Bucket) => (b === 'open' ? rows : rows.filter((r) => bucketOf(r) === b))
  return (
    <div className="stk-situations" role="tablist">
      {(['late', 'today', 'week', 'later', 'open', 'done', 'cancelled'] as Bucket[]).map((b) => {
        const list = ['done', 'cancelled'].includes(b) ? null : count(b)
        return (
          <button key={b} type="button" role="tab" aria-selected={value === b} className={`stk-situation${value === b ? ' active' : ''}`} onClick={() => onChange(b)}>
            {b === 'late' && (list?.length ?? 0) > 0 && <span className="stk-dot red" />}
            {b === 'today' && (list?.length ?? 0) > 0 && <span className="stk-dot amber" />}
            {labels[b]}
            {list && <span className="stk-count">{list.length}</span>}
          </button>
        )
      })}
    </div>
  )
}

const PayablesTab = ({ accounts, onChanged, onCreate }: { accounts: Row[]; onChanged: () => void; onCreate: () => void }) => {
  const [bucket, setBucket] = useState<Bucket>('open')
  const [search, setSearch] = useState('')
  const pending = useApi(() => financeApi.payables({ status: 'pending' }))
  const closed = useApi(() => bucket === 'done' || bucket === 'cancelled' ? financeApi.payables({ status: bucket === 'done' ? 'paid' : 'cancelled' }) : Promise.resolve([]), [bucket])
  const [paying, setPaying] = useState<Row | null>(null)
  const [adjusting, setAdjusting] = useState<Row | null>(null)
  const action = useAction()

  const source = bucket === 'done' || bucket === 'cancelled' ? closed.data ?? [] : (pending.data ?? []).filter((r) => bucket === 'open' || bucketOf(r) === bucket)
  const term = search.trim().toLowerCase()
  const rows = [...source].filter((r) => !term || `${r.description} ${r.supplierName ?? ''} ${r.chartAccountName ?? ''}`.toLowerCase().includes(term))
    .sort((a, b) => bucket === 'done' ? b.dueDate.localeCompare(a.dueDate) : a.dueDate.localeCompare(b.dueDate))
  const total = rows.reduce((s, r) => s + (bucket === 'done' || bucket === 'cancelled' ? r.amount : r.openAmount), 0)
  const loading = bucket === 'done' || bucket === 'cancelled' ? closed.loading && !closed.data : pending.loading && !pending.data

  const cancel = async (row: Row) => {
    const reason = window.prompt('Motivo do cancelamento:')
    if (!reason) return
    const result = await action.run(() => financeApi.cancelPayable(row.id, { reason }))
    if (result) { void pending.reload(); onChanged() }
  }

  return (
    <>
      <BucketPills value={bucket} onChange={setBucket} rows={pending.data ?? []}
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
        <p><strong>{number(rows.length)}</strong> {rows.length === 1 ? 'conta' : 'contas'}<span className="stk-sep" /><strong>{money(total)}</strong> {bucket === 'done' ? 'pagos' : bucket === 'cancelled' ? 'cancelados' : 'em aberto'}</p>
      </div>
      <ErrorMessage message={pending.error || closed.error || action.error} />
      <div className="stk-table">
        {loading ? <Loading /> : rows.length === 0 ? <Empty>{bucket === 'late' ? 'Nenhuma conta vencida.' : 'Nenhuma conta aqui.'}</Empty> : rows.map((row) => {
          const open = ['open', 'partial'].includes(row.status)
          return (
            <div key={row.id} className="fin-row">
              <DueDate value={row.dueDate} done={!open} />
              <span className="fin-row-main">
                <strong title={row.description}>
                  {row.description}
                  {row.recurringExpenseId && <em className="fin-tag"><Repeat size={11} />fixo</em>}
                  {row.estimated && open && <em className="fin-tag warn">valor estimado</em>}
                </strong>
                <small>
                  <span className={open && daysUntil(row.dueDate) < 0 ? 'bad' : ''}>{open ? dueText(row.dueDate) : row.status === 'cancelled' ? 'cancelada' : `paga · venceu em ${date(row.dueDate)}`}</span>
                  {[row.chartAccountName, row.supplierName, row.documentNumber && `doc. ${row.documentNumber}`].filter(Boolean).map((t) => <span key={t}> · {t}</span>)}
                </small>
              </span>
              <span className="fin-row-amount">
                {money(open ? row.openAmount : row.amount)}
                {row.status === 'partial' && <small>de {money(row.amount)}</small>}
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
      {paying && <SettleModal row={paying} kind="pay" accounts={accounts} onClose={() => setPaying(null)} onDone={() => { setPaying(null); void pending.reload(); onChanged() }} />}
      {adjusting && <AdjustModal row={adjusting} onClose={() => setAdjusting(null)} onDone={() => { setAdjusting(null); void pending.reload(); onChanged() }} />}
    </>
  )
}

/** Confirma o valor real de uma conta (a fatura de luz chegou) ou muda o vencimento antes de pagar. */
const AdjustModal = ({ row, onClose, onDone }: { row: Row; onClose: () => void; onDone: () => void }) => {
  const [form, setForm] = useState({ amount: String(row.amount).replace('.', ','), dueDate: row.dueDate })
  const action = useAction()
  const submit = async () => {
    const result = await action.run(() => financeApi.adjustPayable(row.id, { amount: parseDecimal(form.amount), dueDate: form.dueDate }))
    if (result) onDone()
  }
  return (
    <Modal open title={row.estimated ? 'Confirmar o valor da conta' : 'Ajustar a conta'} onClose={onClose} size="sm" footer={<>
      <button type="button" className="stk-btn ghost" onClick={onClose}>Cancelar</button>
      <button type="button" className="stk-btn primary" onClick={() => void submit()} disabled={action.busy}><Check size={16} />Confirmar</button>
    </>}>
      <div className="fin-settle-head">
        <strong>{row.description}</strong>
        <span>{row.estimated ? `Valor estimado ${money(row.amount)}. Digite o valor que veio na fatura.` : `Valor atual ${money(row.amount)}.`}</span>
      </div>
      <ErrorMessage message={action.error} />
      <Field label="Valor da conta (R$)"><input className="form-control" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} inputMode="decimal" autoFocus /></Field>
      <Field label="Vencimento"><input type="date" className="form-control" value={form.dueDate} onChange={(e) => setForm({ ...form, dueDate: e.target.value })} /></Field>
    </Modal>
  )
}

/* ---------- Gastos fixos ---------- */

/** Modelos para começar rápido: nome do gasto e um pedaço do nome da categoria. */
const templates: Array<{ label: string; category: string; dueDay: number; variable?: boolean }> = [
  { label: 'Aluguel', category: 'Aluguel', dueDay: 10 },
  { label: 'Conta de luz', category: 'Energia', dueDay: 15, variable: true },
  { label: 'Conta de água', category: 'Energia', dueDay: 15, variable: true },
  { label: 'Internet e telefone', category: 'Energia', dueDay: 10 },
  { label: 'Salário de funcionário', category: 'Salários', dueDay: 5 },
  { label: 'Pró-labore', category: 'Pró-labore', dueDay: 5 },
  { label: 'Contador', category: 'Contabilidade', dueDay: 10 },
  { label: 'Sistema e softwares', category: 'Sistemas', dueDay: 10 }
]

const monthInput = (iso: string): string => iso.slice(0, 7)
const nextMonthStart = (): string => {
  const d = new Date(`${today()}T12:00:00`)
  d.setMonth(d.getMonth() + 1, 1)
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
}

const FixedForm = ({ item, preset, chart, onClose, onSaved }: { item: Row | null; preset: typeof templates[number] | null; chart: Row[]; onClose: () => void; onSaved: () => void }) => {
  const suppliers = useApi(() => suppliersApi.list())
  const expenseAccounts = chart.filter((c) => c.kind === 'expense' && !['transfer', 'cash_difference', 'sale_refund'].includes(c.systemKey))
  const presetCategory = preset ? expenseAccounts.find((c) => c.name.toLowerCase().includes(preset.category.toLowerCase()))?.id : undefined
  const dayToday = Number(today().slice(8, 10))
  const defaultDay = item?.dueDay ?? preset?.dueDay ?? 10
  const [form, setForm] = useState({
    description: item?.description ?? preset?.label ?? '',
    chartAccountId: item?.chartAccountId ?? presetCategory ?? '',
    supplierId: item?.supplierId ?? '',
    amount: item ? String(item.amount).replace('.', ',') : '',
    dueDay: String(defaultDay),
    variableAmount: item?.variableAmount ?? preset?.variable ?? false,
    // Se o dia do vencimento deste mês já passou, começa no mês que vem.
    startsOn: item ? monthInput(item.startsOn) : defaultDay < dayToday ? nextMonthStart() : today().slice(0, 7),
    endsOn: item?.endsOn ? monthInput(item.endsOn) : '',
    notes: item?.notes ?? ''
  })
  const [startsTouched, setStartsTouched] = useState(Boolean(item))
  const changeDay = (value: string) => setForm({
    ...form, dueDay: value,
    startsOn: startsTouched ? form.startsOn : Number(value) < dayToday ? nextMonthStart() : today().slice(0, 7)
  })
  const action = useAction()
  const submit = async () => {
    if (!form.chartAccountId) { action.setError('Escolha a categoria.'); return }
    const payload = {
      ...form, supplierId: form.supplierId || undefined,
      amount: parseDecimal(form.amount), dueDay: Number(form.dueDay),
      startsOn: `${form.startsOn}-01`, endsOn: form.endsOn ? `${form.endsOn}-01` : undefined
    }
    const result = await action.run(() => item ? financeApi.updateRecurring(item.id, payload) : financeApi.createRecurring(payload))
    if (result) onSaved()
  }
  return (
    <Modal open title={item ? 'Editar gasto fixo' : 'Novo gasto fixo'} onClose={onClose} footer={<>
      <button type="button" className="stk-btn ghost" onClick={onClose}>Cancelar</button>
      <button type="button" className="stk-btn primary" onClick={() => void submit()} disabled={action.busy}>{item ? 'Salvar alterações' : 'Criar gasto fixo'}</button>
    </>}>
      <ErrorMessage message={action.error} />
      <div className="form-grid">
        <Field label="Descrição *" className="span-all"><input className="form-control" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder="Aluguel da loja, salário da Maria..." autoFocus /></Field>
        <Field label="Categoria *">
          <select className="form-select" value={form.chartAccountId} onChange={(e) => setForm({ ...form, chartAccountId: e.target.value })}>
            <option value="" disabled>Escolha</option>
            {expenseAccounts.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </Field>
        <Field label="Fornecedor ou recebedor">
          <select className="form-select" value={form.supplierId} onChange={(e) => setForm({ ...form, supplierId: e.target.value })}>
            <option value="">Nenhum</option>
            {(suppliers.data ?? []).map((sp) => <option key={sp.id} value={sp.id}>{sp.tradeName || sp.legalName}</option>)}
          </select>
        </Field>
        <Field label={form.variableAmount ? 'Valor médio por mês (R$) *' : 'Valor por mês (R$) *'}><input className="form-control" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} inputMode="decimal" /></Field>
        <Field label="Vence todo dia *" hint={Number(form.dueDay) > 28 ? 'Nos meses mais curtos, vence no último dia do mês.' : undefined}>
          <select className="form-select" value={form.dueDay} onChange={(e) => changeDay(e.target.value)}>
            {Array.from({ length: 31 }, (_, i) => <option key={i + 1} value={i + 1}>{i + 1}</option>)}
          </select>
        </Field>
        <label className="fin-check-line span-all">
          <input type="checkbox" className="form-check-input" checked={form.variableAmount} onChange={(e) => setForm({ ...form, variableAmount: e.target.checked })} />
          <span><strong>O valor muda todo mês</strong> (luz, água). A conta nasce com o valor médio e você confirma o valor real quando a fatura chegar.</span>
        </label>
        <Field label="Começa em"><input type="month" className="form-control" value={form.startsOn} onChange={(e) => { setStartsTouched(true); setForm({ ...form, startsOn: e.target.value }) }} /></Field>
        <Field label="Termina em" hint="Deixe vazio se não tem data para acabar."><input type="month" className="form-control" value={form.endsOn} onChange={(e) => setForm({ ...form, endsOn: e.target.value })} /></Field>
        <Field label="Observação" className="span-all"><input className="form-control" value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} placeholder="Contrato, nº do cliente na companhia de energia..." /></Field>
      </div>
    </Modal>
  )
}

const FixedTab = ({ chart }: { chart: Row[] }) => {
  const { data, loading, error, reload } = useApi(() => financeApi.recurring())
  const [editing, setEditing] = useState<{ item: Row | null; preset: typeof templates[number] | null } | null>(null)
  const action = useAction()
  const items: Row[] = data?.items ?? []
  const summary = data?.summary

  const toggle = async (item: Row) => {
    if (item.active && !window.confirm(`Pausar "${item.description}"? As contas futuras que ainda não foram pagas serão canceladas.`)) return
    const result = await action.run(() => financeApi.setRecurringActive(item.id, !item.active))
    if (result) void reload()
  }
  const remove = async (item: Row) => {
    if (!window.confirm(`Excluir o gasto fixo "${item.description}"? As contas já pagas continuam no histórico; as futuras em aberto são apagadas.`)) return
    const result = await action.run(() => financeApi.deleteRecurring(item.id))
    if (result) void reload()
  }

  const statusOf = (item: Row): { label: string; tone: string } => {
    if (!item.active) return { label: 'Pausado', tone: 'muted' }
    if (!item.currentStatus) return { label: `Começa em ${monthShort(item.startsOn)}/${item.startsOn.slice(0, 4)}`, tone: 'muted' }
    if (item.currentStatus === 'paid') return { label: 'Pago neste mês', tone: 'ok' }
    if (item.currentStatus === 'cancelled') return { label: 'Cancelado neste mês', tone: 'muted' }
    const days = daysUntil(item.currentDueDate)
    if (days < 0) return { label: `Venceu dia ${item.currentDueDate.slice(8, 10)}`, tone: 'late' }
    if (days === 0) return { label: 'Vence hoje', tone: 'today' }
    return { label: `Vence dia ${item.currentDueDate.slice(8, 10)}`, tone: '' }
  }

  return (
    <>
      <section className="fin-summary fin-summary-3">
        <div>
          <span className="fin-label">Gastos fixos por mês</span>
          <Big value={summary?.monthlyTotal ?? 0} tone="out" />
          <small>{summary?.activeCount ?? 0} {summary?.activeCount === 1 ? 'gasto ativo' : 'gastos ativos'}</small>
        </div>
        <div>
          <span className="fin-label">Pagos neste mês</span>
          <span className="fin-big">{summary?.paidThisMonth ?? 0}<span className="fin-big-dec"> de {summary?.activeCount ?? 0}</span></span>
          <small>conforme as contas a pagar</small>
        </div>
        <div>
          <span className="fin-label">Falta pagar neste mês</span>
          <Big value={summary?.openThisMonth ?? 0} />
          <small>dos gastos fixos</small>
        </div>
      </section>

      <div className="stk-toolbar">
        <p className="stk-lead">Cada gasto fixo vira sozinho uma conta em "A pagar" todo mês, com o mês seguinte já previsto no fluxo de caixa.</p>
        <div className="stk-actions">
          <button type="button" className="stk-btn primary" onClick={() => setEditing({ item: null, preset: null })}><Plus size={16} />Novo gasto fixo</button>
        </div>
      </div>
      <ErrorMessage message={error || action.error} />

      {loading && !data ? <Loading /> : (
        <>
          {items.length > 0 && (
            <div className="stk-table">
              {items.map((item) => {
                const status = statusOf(item)
                return (
                  <div key={item.id} className={`fin-row fin-fixed${item.active ? '' : ' paused'}`}>
                    <span className="fin-due fin-day"><small>todo dia</small><strong>{item.dueDay}</strong></span>
                    <span className="fin-row-main">
                      <strong title={item.description}>{item.description}{item.variableAmount && <em className="fin-tag">valor varia</em>}</strong>
                      <small>{[item.chartAccountName, item.supplierName, item.endsOn && `até ${date(item.endsOn).slice(3)}`].filter(Boolean).join(' · ')}</small>
                    </span>
                    <span className="fin-row-amount">
                      {money(item.amount)}<small>{item.variableAmount ? 'média por mês' : 'por mês'}</small>
                    </span>
                    <span className="fin-row-actions">
                      <span className={`fin-status ${status.tone}`}>{status.label}</span>
                      <button type="button" className="fin-icon" onClick={() => setEditing({ item, preset: null })} title="Editar" aria-label={`Editar ${item.description}`}><Pencil size={15} /></button>
                      <button type="button" className="fin-icon" onClick={() => void toggle(item)} title={item.active ? 'Pausar' : 'Retomar'} aria-label={`${item.active ? 'Pausar' : 'Retomar'} ${item.description}`}>{item.active ? <Pause size={15} /> : <Play size={15} />}</button>
                      <button type="button" className="fin-icon danger" onClick={() => void remove(item)} title="Excluir" aria-label={`Excluir ${item.description}`}><Trash2 size={15} /></button>
                    </span>
                  </div>
                )
              })}
            </div>
          )}
          <section className={`fin-card fin-templates${items.length ? ' compact' : ''}`}>
            <header className="fin-card-head">
              <div>
                <h3>{items.length ? 'Adicionar outro' : 'Cadastre os gastos que se repetem todo mês'}</h3>
                <p>Escolha um modelo para começar; você só completa o valor e o dia do vencimento.</p>
              </div>
            </header>
            <div className="fin-template-list">
              {templates.map((t) => (
                <button key={t.label} type="button" className="stk-situation" onClick={() => setEditing({ item: null, preset: t })}><Plus size={14} />{t.label}</button>
              ))}
            </div>
          </section>
        </>
      )}
      {editing && <FixedForm item={editing.item} preset={editing.preset} chart={chart} onClose={() => setEditing(null)} onSaved={() => { setEditing(null); void reload() }} />}
    </>
  )
}

const ReceivablesTab = ({ accounts, chart, onChanged }: { accounts: Row[]; chart: Row[]; onChanged: () => void }) => {
  const [bucket, setBucket] = useState<Bucket>('open')
  const [method, setMethod] = useState('')
  const pending = useApi(() => financeApi.receivables({ status: 'pending' }))
  const closed = useApi(() => bucket === 'done' || bucket === 'cancelled' ? financeApi.receivables({ status: bucket === 'done' ? 'received' : 'cancelled' }) : Promise.resolve([]), [bucket])
  const [receiving, setReceiving] = useState<Row | null>(null)
  const [selected, setSelected] = useState<Record<string, boolean>>({})
  const [batchAccount, setBatchAccount] = useState('')
  const [creating, setCreating] = useState(false)
  const [form, setForm] = useState({ description: '', chartAccountId: '', amount: '', dueDate: today(), method: 'outro' })
  const action = useAction()
  const revenueAccounts = chart.filter((c) => c.kind === 'revenue')

  const isClosed = bucket === 'done' || bucket === 'cancelled'
  const rows = (isClosed ? closed.data ?? [] : (pending.data ?? []).filter((r) => bucket === 'open' || bucketOf(r) === bucket))
    .filter((r) => !method || r.method === method)
    .sort((a, b) => isClosed ? b.dueDate.localeCompare(a.dueDate) : a.dueDate.localeCompare(b.dueDate))
  const chosen = rows.filter((r) => selected[r.id])
  const allChosen = !isClosed && rows.length > 0 && chosen.length === rows.length
  const totals = rows.reduce((acc, r) => ({ gross: acc.gross + r.grossAmount, fee: acc.fee + r.feeAmount, net: acc.net + (isClosed ? r.amount : r.openAmount) }), { gross: 0, fee: 0, net: 0 })

  const receiveBatch = async () => {
    const result = await action.run(() => financeApi.receiveMany({ ids: chosen.map((r) => r.id), accountId: batchAccount || accounts.find((a) => a.systemKey === 'main_bank')?.id }))
    if (result) { setSelected({}); void pending.reload(); onChanged() }
  }
  const create = async () => {
    const result = await action.run(() => financeApi.createReceivable({ ...form, chartAccountId: form.chartAccountId || revenueAccounts[0]?.id, amount: parseDecimal(form.amount) }))
    if (result) { setCreating(false); void pending.reload(); onChanged() }
  }

  return (
    <>
      <BucketPills value={bucket} onChange={(b) => { setBucket(b); setSelected({}) }} rows={pending.data ?? []}
        labels={{ late: 'Atrasadas', today: 'Caem hoje', week: 'Próximos 7 dias', later: 'Mais adiante', open: 'Todas em aberto', done: 'Recebidas', cancelled: 'Canceladas' }} />
      <div className="stk-toolbar">
        <div className="stk-segment" role="radiogroup" aria-label="Forma de pagamento">
          {[['', 'Todas'], ['pix', 'Pix'], ['debito', 'Débito'], ['credito', 'Crédito'], ['outro', 'Outras']].map(([value, label]) => (
            <button key={value} type="button" role="radio" aria-checked={method === value} className={method === value ? 'active' : ''} onClick={() => setMethod(value)}>{label}</button>
          ))}
        </div>
        <div className="stk-actions">
          <button type="button" className="stk-btn ghost" onClick={() => { action.setError(''); setCreating(true) }}><Plus size={16} />Nova conta a receber</button>
        </div>
      </div>
      <p className="fin-note">As vendas em Pix e cartão entram aqui já com a taxa da maquininha e o dia previsto do repasse. Quando o dinheiro cair no banco, selecione e dê baixa de uma vez.</p>
      <div className="stk-summary">
        <p>
          <strong>{number(rows.length)}</strong> {rows.length === 1 ? 'lançamento' : 'lançamentos'}
          <span className="stk-sep" />bruto <strong>{money(totals.gross)}</strong>
          <span className="stk-sep" />taxas <strong>{money(totals.fee)}</strong>
          <span className="stk-sep" />líquido <strong>{money(totals.net)}</strong>
        </p>
      </div>
      <ErrorMessage message={pending.error || closed.error || action.error} />
      {chosen.length > 0 && (
        <div className="fin-batch">
          <span><strong>{chosen.length}</strong> selecionado(s) · líquido <strong>{money(chosen.reduce((s, r) => s + r.openAmount, 0))}</strong></span>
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
        {(isClosed ? closed.loading && !closed.data : pending.loading && !pending.data) ? <Loading /> : rows.length === 0 ? <Empty>Nada a receber aqui.</Empty> : rows.map((row) => {
          const open = ['open', 'partial'].includes(row.status)
          return (
            <div key={row.id} className={`fin-row has-check${selected[row.id] ? ' picked' : ''}`}>
              <span className="fin-check">{open && <input type="checkbox" className="form-check-input" checked={Boolean(selected[row.id])} onChange={(e) => setSelected({ ...selected, [row.id]: e.target.checked })} aria-label="Selecionar" />}</span>
              <DueDate value={row.dueDate} done={!open} />
              <span className="fin-row-main">
                <strong>{row.description}</strong>
                <small>
                  {row.method && <span className={`fin-method m-${row.method}`}>{paymentLabels[row.method]}</span>}
                  <span className={open && daysUntil(row.dueDate) < 0 ? 'bad' : ''}>{open ? fallText(row.dueDate) : row.status === 'cancelled' ? 'cancelado' : 'recebido'}</span>
                  {row.customerName && <span> · {row.customerName}</span>}
                </small>
              </span>
              <span className="fin-row-amount">
                {money(open ? row.openAmount : row.amount)}
                <small>{row.feeAmount > 0 ? `bruto ${money(row.grossAmount)} − taxa ${money(row.feeAmount)}` : 'sem taxa'}</small>
              </span>
              <span className="fin-row-actions">{open && <button type="button" className="stk-btn small ghost" onClick={() => setReceiving(row)}>Receber</button>}</span>
            </div>
          )
        })}
      </div>
      {receiving && <SettleModal row={receiving} kind="receive" accounts={accounts} onClose={() => setReceiving(null)} onDone={() => { setReceiving(null); void pending.reload(); onChanged() }} />}
      <Modal open={creating} title="Nova conta a receber" onClose={() => setCreating(false)} size="sm" footer={<>
        <button type="button" className="stk-btn ghost" onClick={() => setCreating(false)}>Cancelar</button>
        <button type="button" className="stk-btn primary" onClick={() => void create()} disabled={action.busy}>Salvar</button>
      </>}>
        <ErrorMessage message={action.error} />
        <Field label="Descrição *"><input className="form-control" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} autoFocus /></Field>
        <Field label="Categoria"><select className="form-select" value={form.chartAccountId} onChange={(e) => setForm({ ...form, chartAccountId: e.target.value })}>{revenueAccounts.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}</select></Field>
        <Field label="Valor (R$) *"><input className="form-control" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} inputMode="decimal" /></Field>
        <Field label="Vencimento *"><input type="date" className="form-control" value={form.dueDate} onChange={(e) => setForm({ ...form, dueDate: e.target.value })} /></Field>
      </Modal>
    </>
  )
}

/* ---------- Contas e extrato ---------- */

const dayTitle = (key: string): string => {
  if (key === today()) return 'Hoje'
  if (key === addDays(today(), -1)) return 'Ontem'
  const label = new Date(`${key}T12:00:00`).toLocaleDateString('pt-BR', { weekday: 'long', day: 'numeric', month: 'long' })
  return label.charAt(0).toUpperCase() + label.slice(1)
}

const AccountsTab = ({ accounts, chart, onChanged }: { accounts: Row[]; chart: Row[]; onChanged: () => void }) => {
  const [accountId, setAccountId] = useState('')
  const [period, setPeriod] = useState(30)
  const start = addDays(today(), -period)
  const { data, loading, error, reload } = useApi(() => financeApi.transactions({ accountId, start, end: today() }), [accountId, start])
  const [creating, setCreating] = useState<'in' | 'out' | 'transfer' | null>(null)
  const [form, setForm] = useState({ accountId: '', targetAccountId: '', chartAccountId: '', amount: '', description: '', occurredAt: today() })
  const [newAccount, setNewAccount] = useState<{ name: string; kind: string; openingBalance: string } | null>(null)
  const action = useAction()

  const submit = async () => {
    const result = await action.run(() => financeApi.createTransaction({
      kind: creating, accountId: form.accountId || accountId || accounts[0]?.id, targetAccountId: form.targetAccountId, amount: parseDecimal(form.amount),
      description: form.description, occurredAt: form.occurredAt,
      chartAccountId: form.chartAccountId || chart.find((c) => c.kind === (creating === 'in' ? 'revenue' : 'expense') && !c.systemKey)?.id
    }))
    if (result) { setCreating(null); void reload(); onChanged() }
  }
  const saveAccount = async () => {
    if (!newAccount) return
    const result = await action.run(() => financeApi.createAccount({ ...newAccount, openingBalance: parseDecimal(newAccount.openingBalance || '0') }))
    if (result) { setNewAccount(null); onChanged() }
  }
  const open = (kind: 'in' | 'out' | 'transfer') => { action.setError(''); setForm({ ...form, accountId: accountId || accounts[0]?.id || '', amount: '', description: '' }); setCreating(kind) }

  const rows = data ?? []
  const days: Array<{ key: string; rows: Row[]; net: number }> = []
  for (const row of rows) {
    const key = String(row.occurredAt).slice(0, 10)
    const signed = row.direction === 'in' ? row.amount : -row.amount
    const last = days[days.length - 1]
    if (last?.key === key) { last.rows.push(row); last.net += signed } else days.push({ key, rows: [row], net: signed })
  }
  const totalIn = rows.filter((r) => r.direction === 'in').reduce((s, r) => s + r.amount, 0)
  const totalOut = rows.filter((r) => r.direction !== 'in').reduce((s, r) => s + r.amount, 0)

  return (
    <>
      <div className="fin-accounts">
        {accounts.map((a) => (
          <button key={a.id} type="button" className={`fin-account${accountId === a.id ? ' active' : ''}`} onClick={() => setAccountId(accountId === a.id ? '' : a.id)} aria-pressed={accountId === a.id}>
            <span className="fin-account-kind"><Wallet size={15} strokeWidth={1.7} />{kindLabel[a.kind] ?? a.kind}</span>
            <strong>{a.name}</strong>
            <Big value={a.balance} tone={a.balance < 0 ? 'out' : undefined} />
          </button>
        ))}
        <button type="button" className="fin-account add" onClick={() => setNewAccount({ name: '', kind: 'bank', openingBalance: '' })}><Plus size={18} />Nova conta</button>
      </div>

      <div className="stk-toolbar">
        <div className="stk-segment" role="radiogroup" aria-label="Período">
          {[7, 30, 90].map((p) => <button key={p} type="button" role="radio" aria-checked={period === p} className={period === p ? 'active' : ''} onClick={() => setPeriod(p)}>{p} dias</button>)}
        </div>
        <div className="stk-actions">
          <button type="button" className="stk-btn ghost" onClick={() => open('in')}><ArrowDownLeft size={16} />Entrada</button>
          <button type="button" className="stk-btn ghost" onClick={() => open('out')}><ArrowUpRight size={16} />Saída</button>
          <button type="button" className="stk-btn ghost" onClick={() => open('transfer')}><ArrowLeftRight size={16} />Transferência</button>
        </div>
      </div>
      <div className="stk-summary">
        <p>
          {accountId ? accounts.find((a) => a.id === accountId)?.name : 'Todas as contas'}
          <span className="stk-sep" />entrou <strong className="fin-in">{money(totalIn)}</strong>
          <span className="stk-sep" />saiu <strong className="fin-out">{money(totalOut)}</strong>
        </p>
        {accountId && <button type="button" className="stk-link" onClick={() => setAccountId('')}>Ver todas as contas</button>}
      </div>
      <ErrorMessage message={error} />
      {loading && !data ? <Loading /> : days.length === 0 ? <div className="stk-table"><Empty>Nenhum lançamento no período.</Empty></div> : (
        <div className="stk-days">
          {days.map((day) => (
            <section key={day.key} className="stk-day">
              <h3>{dayTitle(day.key)}<span>{day.net >= 0 ? '+' : '−'}{money(Math.abs(day.net))} no dia</span></h3>
              <div className="stk-table">
                {day.rows.map((row) => (
                  <div key={row.id} className="fin-tx">
                    <span className={`fin-tx-icon ${row.direction === 'in' ? 'in' : 'out'}`}>{row.direction === 'in' ? <ArrowDownLeft size={16} /> : <ArrowUpRight size={16} />}</span>
                    <span className="fin-row-main">
                      <strong title={row.description}>{row.description}</strong>
                      <small>{[row.chartAccountName, !accountId && row.accountName].filter(Boolean).join(' · ')}</small>
                    </span>
                    <span className={`fin-tx-amount ${row.direction === 'in' ? 'in' : 'out'}`}>{row.direction === 'in' ? '+' : '−'}{money(row.amount)}</span>
                  </div>
                ))}
              </div>
            </section>
          ))}
        </div>
      )}

      <Modal open={Boolean(creating)} title={creating === 'transfer' ? 'Transferência entre contas' : creating === 'in' ? 'Entrada de dinheiro' : 'Saída de dinheiro'} onClose={() => setCreating(null)} size="sm" footer={<>
        <button type="button" className="stk-btn ghost" onClick={() => setCreating(null)}>Cancelar</button>
        <button type="button" className="stk-btn primary" onClick={() => void submit()} disabled={action.busy}>Lançar</button>
      </>}>
        <ErrorMessage message={action.error} />
        <Field label={creating === 'transfer' ? 'Sai da conta' : 'Conta'}><select className="form-select" value={form.accountId} onChange={(e) => setForm({ ...form, accountId: e.target.value })}>{accounts.map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}</select></Field>
        {creating === 'transfer' ? (
          <Field label="Entra na conta"><select className="form-select" value={form.targetAccountId} onChange={(e) => setForm({ ...form, targetAccountId: e.target.value })}><option value="">Selecione</option>{accounts.filter((a) => a.id !== form.accountId).map((a) => <option key={a.id} value={a.id}>{a.name}</option>)}</select></Field>
        ) : (
          <Field label="Categoria"><select className="form-select" value={form.chartAccountId} onChange={(e) => setForm({ ...form, chartAccountId: e.target.value })}>
            {chart.filter((c) => c.kind === (creating === 'in' ? 'revenue' : 'expense') && !c.systemKey).map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select></Field>
        )}
        <Field label="Valor (R$) *"><input className="form-control" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} inputMode="decimal" autoFocus /></Field>
        <Field label="Descrição *"><input className="form-control" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder={creating === 'transfer' ? 'Depósito do caixa no banco' : ''} /></Field>
        <Field label="Data"><input type="date" className="form-control" value={form.occurredAt} onChange={(e) => setForm({ ...form, occurredAt: e.target.value })} /></Field>
      </Modal>
      <Modal open={Boolean(newAccount)} title="Nova conta" onClose={() => setNewAccount(null)} size="sm" footer={<>
        <button type="button" className="stk-btn ghost" onClick={() => setNewAccount(null)}>Cancelar</button>
        <button type="button" className="stk-btn primary" onClick={() => void saveAccount()} disabled={action.busy}>Criar conta</button>
      </>}>
        <ErrorMessage message={action.error} />
        {newAccount && <>
          <Field label="Nome *"><input className="form-control" value={newAccount.name} onChange={(e) => setNewAccount({ ...newAccount, name: e.target.value })} placeholder="Banco do Brasil, Cofre..." autoFocus /></Field>
          <Field label="Tipo"><select className="form-select" value={newAccount.kind} onChange={(e) => setNewAccount({ ...newAccount, kind: e.target.value })}><option value="bank">Banco</option><option value="cash">Dinheiro</option><option value="acquirer">Maquininha e Pix a receber</option></select></Field>
          <Field label="Saldo de hoje (R$)"><input className="form-control" value={newAccount.openingBalance} onChange={(e) => setNewAccount({ ...newAccount, openingBalance: e.target.value })} inputMode="decimal" /></Field>
        </>}
      </Modal>
    </>
  )
}

/* ---------- Fluxo de caixa ---------- */

const CashFlowTab = () => {
  const [ahead, setAhead] = useState(30)
  const range = { start: addDays(today(), -7), end: addDays(today(), ahead) }
  const { data, loading, error } = useApi(() => financeApi.cashFlow(range), [range.start, range.end])
  const days: Row[] = data?.days ?? []
  const moving = days.filter((d) => d.realizedIn || d.realizedOut || d.expectedIn || d.expectedOut)
  const lowest = days.reduce<Row | null>((lo, d) => (!lo || d.projectedBalance < lo.projectedBalance ? d : lo), null)
  return (
    <>
      <div className="stk-toolbar">
        <div className="stk-segment" role="radiogroup" aria-label="Previsão">
          {[30, 60, 90].map((p) => <button key={p} type="button" role="radio" aria-checked={ahead === p} className={ahead === p ? 'active' : ''} onClick={() => setAhead(p)}>Próximos {p} dias</button>)}
        </div>
        <p className="stk-lead">Os últimos 7 dias mostram o que já aconteceu; daqui para frente, o que está previsto.</p>
      </div>
      <ErrorMessage message={error} />
      {loading && !data ? <Loading /> : data && (
        <>
          <section className="fin-summary">
            <div><span className="fin-label">Saldo há 7 dias</span><Big value={data.openingBalance} /></div>
            <div><span className="fin-label">Previsto em {ahead} dias</span><Big value={days.at(-1)?.projectedBalance ?? data.openingBalance} tone="auto" /></div>
            <div><span className="fin-label">Menor saldo previsto</span>{lowest ? <><Big value={lowest.projectedBalance} tone="auto" /><small>em {date(lowest.day)}</small></> : <Big value={0} />}</div>
            <div>
              <span className="fin-label">Previsto no período</span>
              <small className="fin-late">vai entrar <strong className="fin-in">{money(days.reduce((s, d) => s + d.expectedIn, 0))}</strong></small>
              <small className="fin-late">vai sair <strong className="fin-out">{money(days.reduce((s, d) => s + d.expectedOut, 0))}</strong></small>
            </div>
          </section>
          <section className="fin-card">
            <header className="fin-card-head">
              <h3>Saldo dia a dia</h3>
              <div className="fin-legend"><span><i className="l-line" />Saldo</span><span><i className="l-in" />Entradas</span><span><i className="l-out" />Saídas</span></div>
            </header>
            <FlowChart days={days} />
          </section>
          <div className="stk-table">
            <div className="stk-head fin-flow-grid" aria-hidden><span>Dia</span><span className="num">Entrou</span><span className="num">Saiu</span><span className="num">Vai entrar</span><span className="num">Vai sair</span><span className="num">Saldo</span></div>
            {moving.length === 0 ? <Empty>Sem movimento no período.</Empty> : moving.map((d) => (
              <div key={d.day} className={`fin-flow-row fin-flow-grid${d.day === today() ? ' is-today' : ''}`}>
                <span>{d.day === today() ? 'Hoje' : date(d.day)}</span>
                <span className="num fin-in">{d.realizedIn ? money(d.realizedIn) : ''}</span>
                <span className="num fin-out">{d.realizedOut ? money(d.realizedOut) : ''}</span>
                <span className="num">{d.expectedIn ? money(d.expectedIn) : ''}</span>
                <span className="num">{d.expectedOut ? money(d.expectedOut) : ''}</span>
                <span className={`num fin-flow-balance${d.projectedBalance < 0 ? ' bad' : ''}`}>{money(d.projectedBalance)}</span>
              </div>
            ))}
          </div>
        </>
      )}
    </>
  )
}

/* ---------- Resultado (DRE) ---------- */

const monthRange = (offset: number): { start: string; end: string } => {
  const now = new Date()
  const first = new Date(now.getFullYear(), now.getMonth() + offset, 1)
  const last = offset === 0 ? new Date(`${today()}T12:00:00`) : new Date(now.getFullYear(), now.getMonth() + offset + 1, 0)
  const iso = (d: Date) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
  return { start: iso(first), end: iso(last) }
}

const DreTab = () => {
  const presets: Array<{ key: string; label: string; range: () => { start: string; end: string } }> = [
    { key: 'month', label: 'Este mês', range: () => monthRange(0) },
    { key: 'last', label: 'Mês passado', range: () => monthRange(-1) },
    { key: 'quarter', label: 'Últimos 3 meses', range: () => ({ start: monthRange(-2).start, end: today() }) },
    { key: 'year', label: 'Este ano', range: () => ({ start: `${today().slice(0, 4)}-01-01`, end: today() }) }
  ]
  const [preset, setPreset] = useState('month')
  const range = presets.find((p) => p.key === preset)!.range()
  const { data, loading, error } = useApi(() => financeApi.dre(range), [range.start, range.end])
  const result = data?.lines?.find((l: Row) => l.key === 'resultado')?.value ?? 0
  return (
    <>
      <div className="stk-toolbar">
        <div className="stk-segment" role="radiogroup" aria-label="Período">
          {presets.map((p) => <button key={p.key} type="button" role="radio" aria-checked={preset === p.key} className={preset === p.key ? 'active' : ''} onClick={() => setPreset(p.key)}>{p.label}</button>)}
        </div>
        {data && (
          <div className="stk-actions">
            <button type="button" className="stk-btn ghost" onClick={() => downloadCsv(`resultado_${range.start}_${range.end}.csv`, [{ key: 'label', label: 'Linha' }, { key: 'value', label: 'Valor' }], data.lines)}><Download size={16} />Exportar</button>
          </div>
        )}
      </div>
      <ErrorMessage message={error} />
      {loading && !data ? <Loading /> : data && (
        <div className="fin-dre-layout">
          <section className="fin-card fin-dre">
            <header className="fin-card-head">
              <div>
                <h3>Quanto a farmácia ganhou</h3>
                <p>{date(data.start)} a {date(data.end)} · {number(data.salesCount)} {data.salesCount === 1 ? 'venda' : 'vendas'}</p>
              </div>
            </header>
            <ul>
              {data.lines.filter((line: Row) => line.total || line.value !== 0 || line.level === 0).map((line: Row) => (
                <li key={line.key} className={`${line.total ? 'total' : ''} ${line.key === 'resultado' ? 'result' : ''} level-${line.level}`}>
                  <span>{line.label.replace(/^[(=+\-)\s]+/, '').replace(/^\(-\)\s*/, '')}</span>
                  {line.key === 'resultado'
                    ? <Big value={line.value} tone="auto" />
                    : <span className={line.value < 0 ? 'fin-out' : ''}>{line.value < 0 ? '−' : ''}{money(Math.abs(line.value))}</span>}
                </li>
              ))}
            </ul>
          </section>
          <aside className="fin-dre-side">
            <div className={`fin-verdict ${result >= 0 ? 'good' : 'bad'}`}>
              <strong>{result >= 0 ? 'Lucro no período' : 'Prejuízo no período'}</strong>
              <span>{result >= 0 ? 'As vendas cobriram o custo dos remédios e as despesas.' : 'As despesas passaram do que as vendas deixaram de lucro.'}</span>
            </div>
            <dl className="stk-facts fin-facts">
              <div><dt>Margem bruta</dt><dd><strong>{number(data.indicators.grossMarginPercent, 1)}%</strong></dd><small>o que sobra da venda depois do custo do remédio</small></div>
              <div><dt>Margem líquida</dt><dd><strong>{number(data.indicators.netMarginPercent, 1)}%</strong></dd><small>o que sobra depois de todas as despesas</small></div>
              <div><dt>Ticket médio</dt><dd><strong>{money(data.indicators.averageTicket)}</strong></dd><small>valor médio por venda</small></div>
            </dl>
            <p className="fin-note">Vendas entram pela data da venda e despesas pelo mês de referência. O custo dos remédios usa o custo real de cada lote vendido. Impostos entram quando lançados como despesa na categoria "Impostos sobre vendas".</p>
          </aside>
        </div>
      )}
    </>
  )
}

/* ---------- Taxas e categorias ---------- */

const SettingsTab = ({ chart, reloadChart }: { chart: Row[]; reloadChart: () => void }) => {
  const settings = useApi(() => financeApi.paymentSettings())
  const [values, setValues] = useState<Record<string, { feePercent: string; settlementDays: string }>>({})
  const [newChart, setNewChart] = useState({ code: '', name: '', kind: 'expense', dreGroup: 'outras_despesas' })
  const [saved, setSaved] = useState(false)
  const action = useAction()
  const current = (method: string, key: 'feePercent' | 'settlementDays') =>
    values[method]?.[key] ?? String(settings.data?.find((s) => s.method === method)?.[key] ?? '').replace('.', ',')
  const saveSettings = async () => {
    const result = await action.run(() => financeApi.savePaymentSettings({
      settings: (settings.data ?? []).map((s) => ({ method: s.method, feePercent: parseDecimal(current(s.method, 'feePercent')), settlementDays: Number(current(s.method, 'settlementDays')) }))
    }))
    if (result) { setValues({}); setSaved(true); void settings.reload() }
  }
  const addChart = async () => {
    const result = await action.run(() => financeApi.createChart(newChart))
    if (result) { setNewChart({ code: '', name: '', kind: 'expense', dreGroup: 'outras_despesas' }); reloadChart() }
  }
  const groups: Record<string, string> = {
    receita_bruta: 'Receita bruta', deducoes: 'Deduções (impostos)', cmv: 'Custo dos remédios', despesa_pessoal: 'Pessoal', despesa_ocupacao: 'Ocupação',
    despesa_administrativa: 'Administrativa', despesa_comercial: 'Comercial', despesa_financeira: 'Financeira', receita_financeira: 'Receita financeira',
    outras_receitas: 'Outras receitas', outras_despesas: 'Outras despesas', nao_operacional: 'Fora do resultado'
  }
  const section = (kind: 'revenue' | 'expense'): ReactNode => (
    <ul className="fin-chart-list">
      {chart.filter((c) => c.kind === kind).map((c) => (
        <li key={c.id}><span>{c.name}{c.systemKey && <em> · do sistema</em>}</span><small>{groups[c.dreGroup]}</small></li>
      ))}
    </ul>
  )
  return (
    <>
      <ErrorMessage message={action.error} />
      <section className="fin-card">
        <header className="fin-card-head">
          <div>
            <h3>Taxas e prazos da maquininha e do Pix</h3>
            <p>Use os valores do seu contrato. Valem para as próximas vendas. No crédito parcelado, a 1ª parcela cai no prazo abaixo e as outras a cada 30 dias.</p>
          </div>
          <button type="button" className="stk-btn primary" onClick={() => void saveSettings()} disabled={action.busy}>{saved && !Object.keys(values).length ? <><Check size={16} />Salvo</> : 'Salvar taxas'}</button>
        </header>
        <div className="fin-fees">
          {(settings.data ?? []).filter((s) => s.method !== 'dinheiro').map((s) => (
            <div key={s.method} className="fin-fee">
              <strong>{paymentLabels[s.method]}</strong>
              <label>Taxa
                <span className="fin-input-suffix"><input value={current(s.method, 'feePercent')} inputMode="decimal" onChange={(e) => { setSaved(false); setValues({ ...values, [s.method]: { feePercent: e.target.value, settlementDays: current(s.method, 'settlementDays') } }) }} />%</span>
              </label>
              <label>Cai em
                <span className="fin-input-suffix"><input value={current(s.method, 'settlementDays')} inputMode="numeric" onChange={(e) => { setSaved(false); setValues({ ...values, [s.method]: { feePercent: current(s.method, 'feePercent'), settlementDays: e.target.value } }) }} />dias</span>
              </label>
            </div>
          ))}
        </div>
      </section>
      <div className="fin-two">
        <section className="fin-card">
          <header className="fin-card-head"><h3>Categorias de despesa</h3></header>
          {section('expense')}
        </section>
        <section className="fin-card">
          <header className="fin-card-head"><h3>Categorias de receita</h3></header>
          {section('revenue')}
          <h4 className="fin-subhead">Nova categoria</h4>
          <div className="fin-new-chart">
            <input className="form-control" value={newChart.code} onChange={(e) => setNewChart({ ...newChart, code: e.target.value })} placeholder="Código, ex. 3.12" aria-label="Código" />
            <input className="form-control" value={newChart.name} onChange={(e) => setNewChart({ ...newChart, name: e.target.value })} placeholder="Nome da categoria" aria-label="Nome" />
            <select className="form-select" value={newChart.kind} onChange={(e) => setNewChart({ ...newChart, kind: e.target.value })} aria-label="Tipo"><option value="expense">Despesa</option><option value="revenue">Receita</option></select>
            <select className="form-select" value={newChart.dreGroup} onChange={(e) => setNewChart({ ...newChart, dreGroup: e.target.value })} aria-label="Linha do resultado">
              {Object.entries(groups).filter(([k]) => !['receita_bruta', 'cmv'].includes(k)).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
            </select>
            <button type="button" className="stk-btn ghost" onClick={() => void addChart()} disabled={!newChart.code || !newChart.name}><Plus size={16} />Adicionar</button>
          </div>
        </section>
      </div>
      <p className="fin-note">Total de categorias: {chart.length}. As marcadas "do sistema" são usadas automaticamente pelas vendas, compras e taxas.</p>
    </>
  )
}

export default Finance
