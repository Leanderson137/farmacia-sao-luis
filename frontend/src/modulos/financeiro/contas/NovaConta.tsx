import { useState } from 'react'
import { Campo, MensagemDeErro, Modal } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { lerDecimal } from '@/comum/utils/formato'
import { contasApi } from '../api'

/** Cadastra uma conta (banco, dinheiro ou maquininha) com o saldo que ela tem hoje. */
export const NovaConta = ({ onClose, onSaved }: { onClose: () => void; onSaved: () => void }) => {
  const [form, setForm] = useState({ name: '', kind: 'bank', openingBalance: '' })
  const action = useAcao()
  const submit = async () => {
    const result = await action.run(() => contasApi.cadastrar({ ...form, openingBalance: lerDecimal(form.openingBalance) }))
    if (result) onSaved()
  }
  return (
    <Modal open title="Nova conta" onClose={onClose} size="sm" footer={<>
      <button type="button" className="stk-btn ghost" onClick={onClose}>Cancelar</button>
      <button type="button" className="stk-btn primary" onClick={() => void submit()} disabled={action.busy}>Criar conta</button>
    </>}>
      <MensagemDeErro message={action.error} />
      <Campo label="Nome *"><input className="form-control" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} placeholder="Banco do Brasil, Cofre..." autoFocus /></Campo>
      <Campo label="Tipo"><select className="form-select" value={form.kind} onChange={(e) => setForm({ ...form, kind: e.target.value })}><option value="bank">Banco</option><option value="cash">Dinheiro</option><option value="acquirer">Maquininha e Pix a receber</option></select></Campo>
      <Campo label="Saldo de hoje (R$)"><input className="form-control" value={form.openingBalance} onChange={(e) => setForm({ ...form, openingBalance: e.target.value })} inputMode="decimal" /></Campo>
    </Modal>
  )
}
