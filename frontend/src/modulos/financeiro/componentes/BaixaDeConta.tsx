import { useState } from 'react'
import { Check } from 'lucide-react'
import { Campo, MensagemDeErro, Modal } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { hoje } from '@/comum/utils/datas'
import { formatarDinheiro, lerDecimal } from '@/comum/utils/formato'
import { contasPagarApi, contasReceberApi } from '../api'
import { textoDoVencimento } from '../prazos'
import type { ContaFinanceiraResponse, ContaPagarResponse } from '../tipos'

/** O que a baixa precisa saber da conta, a pagar ou a receber. */
type ContaEmAberto = Pick<ContaPagarResponse, 'id' | 'description' | 'dueDate' | 'openAmount'>

/** Registra o pagamento de uma conta ou o recebimento de um valor, inteiro ou em parte. */
export const BaixaDeConta = ({ row, kind, accounts, onClose, onDone }: { row: ContaEmAberto; kind: 'pay' | 'receive'; accounts: ContaFinanceiraResponse[]; onClose: () => void; onDone: () => void }) => {
  const defaultAccount = accounts.find((a) => a.systemKey === 'main_bank')?.id ?? accounts[0]?.id ?? ''
  const [form, setForm] = useState({ accountId: defaultAccount, amount: String(row.openAmount).replace('.', ','), date: hoje() })
  const action = useAcao()
  const submit = async () => {
    const payload = { accountId: form.accountId, amount: lerDecimal(form.amount) }
    const result = await action.run(async () => {
      if (kind === 'pay') await contasPagarApi.pagar(row.id, { ...payload, paidAt: form.date })
      else await contasReceberApi.receber(row.id, { ...payload, receivedAt: form.date })
      return true
    })
    if (result) onDone()
  }
  return (
    <Modal open title={kind === 'pay' ? 'Registrar pagamento' : 'Registrar recebimento'} onClose={onClose} size="sm" footer={<>
      <button type="button" className="stk-btn ghost" onClick={onClose}>Cancelar</button>
      <button type="button" className="stk-btn primary" onClick={() => void submit()} disabled={action.busy}><Check size={16} />{kind === 'pay' ? 'Confirmar pagamento' : 'Confirmar recebimento'}</button>
    </>}>
      <div className="fin-settle-head">
        <strong>{row.description}</strong>
        <span>{textoDoVencimento(row.dueDate)} · em aberto {formatarDinheiro(row.openAmount)}</span>
      </div>
      <MensagemDeErro message={action.error} />
      <Campo label={kind === 'pay' ? 'Pago com a conta' : 'Recebido na conta'}>
        <select className="form-select" value={form.accountId} onChange={(e) => setForm({ ...form, accountId: e.target.value })}>
          {accounts.map((a) => <option key={a.id} value={a.id}>{a.name} ({formatarDinheiro(a.balance)})</option>)}
        </select>
      </Campo>
      <Campo label="Valor (R$)" hint="Para pagar só uma parte, informe um valor menor."><input className="form-control" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} inputMode="decimal" /></Campo>
      <Campo label="Data"><input type="date" className="form-control" value={form.date} onChange={(e) => setForm({ ...form, date: e.target.value })} /></Campo>
    </Modal>
  )
}
