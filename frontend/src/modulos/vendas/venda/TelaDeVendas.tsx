import { Layout } from '@/comum/layout/Layout'
import { BarraDeEtapas } from './componentes/BarraDeEtapas'
import { BuscaDeProdutos } from './componentes/BuscaDeProdutos'
import { Cupom } from './componentes/Cupom'
import { teclasDasEtapas } from './etapas/etapas'
import { EtapaCliente } from './etapas/EtapaCliente'
import { EtapaDesconto } from './etapas/EtapaDesconto'
import { EtapaItens } from './etapas/EtapaItens'
import { EtapaPagamento } from './etapas/EtapaPagamento'
import { EtapaReceita } from './etapas/EtapaReceita'
import { VendaConcluida } from './etapas/VendaConcluida'
import { useAtalhos } from './useAtalhos'
import { useVenda } from './useVenda'
import './estilos/index.css'

const conteudoDasEtapas = { itens: EtapaItens, cliente: EtapaCliente, receita: EtapaReceita, desconto: EtapaDesconto, pagamento: EtapaPagamento }

/**
 * PDV, todo operável pelo teclado: busca à esquerda, uma pergunta por vez no meio e o cupom à direita.
 * As regras ficam em useVenda; os atalhos, em useAtalhos.
 */
export const TelaDeVendas = () => {
  const venda = useVenda()
  useAtalhos(venda)
  const { step, finishing, done } = venda
  const Conteudo = conteudoDasEtapas[step]

  return (
    <Layout>
      <div className="pdv">
        <BuscaDeProdutos venda={venda} />
        <section className="pdv-checkout" aria-label="Venda atual">
          <div className="pdv-stage">
            <BarraDeEtapas venda={venda} />
            <div className="pdv-body" ref={venda.refs.body}>
              {finishing && done ? <VendaConcluida sale={done} run={venda.run} /> : <Conteudo venda={venda} />}
            </div>
            {!finishing && <p className="pdv-keys">{teclasDasEtapas[step]}</p>}
          </div>
          <Cupom venda={venda} />
        </section>
      </div>
    </Layout>
  )
}
