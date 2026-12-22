import { CamposDaReceita } from '@/modulos/controlados'
import { Opcao } from '../componentes/Opcao'
import { Pergunta } from '../componentes/Pergunta'
import { enterVaiParaOProximoCampo } from '../teclado'
import type { Venda } from '../useVenda'

/** Etapa da receita: os dados da que fica retida ou só a confirmação de que foi apresentada. */
export const EtapaReceita = ({ venda: { receita, next, busy } }: { venda: Venda }) => {
  const { retained, presented, prescription, setPrescription, prescriptionPresented } = receita
  if (retained.length) {
    return (
      <Pergunta title="Dados da receita" hint="Obrigatórios para o livro de controlados. Enter passa para o próximo campo.">
        <div className="pdv-rx" onKeyDown={(event) => enterVaiParaOProximoCampo(event, next)}>
          <CamposDaReceita value={prescription} onChange={setPrescription} productNames={retained.map((l) => l.product.name)} disabled={busy} />
        </div>
      </Pergunta>
    )
  }
  return (
    <Pergunta title="A receita foi apresentada?" hint={<>Exigida para {presented.map((l) => l.product.name).join(', ')}.</>}>
      <div className="pdv-choices">
        <Opcao n={1} label="Sim" detail="Conferi a receita" onClick={receita.confirmPrescription} autoFocus active={prescriptionPresented} />
        <Opcao n={2} label="Não" detail={presented.length === 1 ? 'Tirar o item da venda' : 'Tirar esses itens da venda'} onClick={receita.removePrescriptionItems} />
      </div>
    </Pergunta>
  )
}
