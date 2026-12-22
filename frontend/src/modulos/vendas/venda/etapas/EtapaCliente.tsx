import { formatarCpf } from '@/comum/utils/cpf'
import { Opcao } from '../componentes/Opcao'
import { Pergunta } from '../componentes/Pergunta'
import { enterVaiParaOProximoCampo } from '../teclado'
import type { Venda } from '../useVenda'

/** Etapa do cliente: identificar pelo CPF, cadastrar na hora ou seguir sem CPF. */
export const EtapaCliente = ({ venda: { cliente, next } }: { venda: Venda }) => {
  const { customer, mode, cpf, setCpf, newCustomer, setNewCustomer } = cliente
  if (customer) {
    return (
      <Pergunta title="Cliente identificado" hint={<>CPF {formatarCpf(customer.cpf)}{customer.phone ? ` · ${customer.phone}` : ''}</>}>
        <div className="pdv-choices">
          <Opcao n={1} label={customer.name.split(' ').slice(0, 3).join(' ')} detail="Continuar com este cliente" onClick={next} autoFocus />
          <Opcao n={2} label="Trocar cliente" detail="Digitar outro CPF ou seguir sem" onClick={cliente.changeCustomer} />
        </div>
      </Pergunta>
    )
  }
  if (mode === 'cpf') {
    return (
      <Pergunta title="CPF do cliente" hint="Digite o CPF e aperte Enter. Com o campo vazio, a venda segue sem CPF.">
        <form className="pdv-form" onSubmit={(event) => { event.preventDefault(); void cliente.lookupCustomer() }}>
          <input className="pdv-big-input" value={formatarCpf(cpf)} onChange={(event) => setCpf(event.target.value)}
            placeholder="000.000.000-00" inputMode="numeric" autoFocus aria-label="CPF do cliente"
            onKeyDown={(event) => { if (event.key === 'Enter') { event.preventDefault(); void cliente.lookupCustomer() } }} />
          <button type="button" className="pdv-choice pdv-choice-quiet" onClick={cliente.withoutCustomer}>
            <span className="pdv-choice-text"><strong>Continuar sem CPF</strong></span>
            <kbd className="pdv-enter">Enter</kbd>
          </button>
        </form>
      </Pergunta>
    )
  }
  if (mode === 'askRegister') {
    return (
      <Pergunta title="CPF sem cadastro" hint={<>O CPF {formatarCpf(cpf)} ainda não está cadastrado. Quer cadastrar o cliente?</>}>
        <div className="pdv-choices">
          <Opcao n={1} label="Sim, cadastrar" detail="Nome e telefone, leva poucos segundos" onClick={cliente.startRegister} autoFocus />
          <Opcao n={2} label="Não" detail="Seguir sem CPF" onClick={cliente.withoutCustomer} />
        </div>
      </Pergunta>
    )
  }
  return (
    <Pergunta title="Cadastrar cliente" hint="Enter passa para o próximo campo; no último, cadastra e segue.">
      <form className="pdv-form" onSubmit={(event) => { event.preventDefault(); void cliente.registerCustomer() }} onKeyDown={(event) => enterVaiParaOProximoCampo(event, next)}>
        <label className="pdv-field">CPF
          <input value={formatarCpf(cpf)} onChange={(event) => setCpf(event.target.value)} placeholder="000.000.000-00" inputMode="numeric" />
        </label>
        <label className="pdv-field">Nome
          <input value={newCustomer.name} onChange={(event) => setNewCustomer({ ...newCustomer, name: event.target.value })} autoFocus />
        </label>
        <label className="pdv-field"><span>Telefone <small>opcional</small></span>
          <input value={newCustomer.phone} onChange={(event) => setNewCustomer({ ...newCustomer, phone: event.target.value })} inputMode="tel" placeholder="(85) 9 0000-0000" />
        </label>
      </form>
    </Pergunta>
  )
}
