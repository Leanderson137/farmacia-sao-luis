import { useState } from 'react'
import { Plus, Trash2 } from 'lucide-react'
import { Campo, MensagemDeErro, Modal, Tabela } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { hoje } from '@/comum/utils/datas'
import { escreverDecimal, formatarDinheiro, lerDecimal } from '@/comum/utils/formato'
import { catalogoApi } from '@/modulos/anvisa'
import { SeletorDeProduto } from '@/modulos/produtos'
import { notasApi } from '../api'
import type { FornecedorResponse } from '../tipos'
import { type Parcela, sugerirParcelas } from './parcelas'

/** Os campos de um item da nota, como a pessoa digita. */
interface LinhaDaNota { productId: string; lotNumber: string; expirationDate: string; manufactureDate: string; quantity: string; unitCost: string }

/** De onde a nota começa: vazia ou com o que falta receber de um pedido. */
export interface RascunhoDaNota { supplierId?: string; purchaseOrderId?: string; items: LinhaDaNota[] }

const linhaVazia = (): LinhaDaNota => ({ productId: '', lotNumber: '', expirationDate: '', manufactureDate: '', quantity: '', unitCost: '' })

export const FormularioDaNota = ({ draft, suppliers, onClose, onSaved }: {
  draft: RascunhoDaNota; suppliers: FornecedorResponse[]; onClose: () => void; onSaved: () => void
}) => {
  // Preço Fábrica da CMED por produto: o distribuidor não pode cobrar acima dele.
  const factoryPrices = useConsulta(() => catalogoApi.precosFabrica())
  const [head, setHead] = useState({
    supplierId: draft.supplierId ?? suppliers[0]?.id ?? '', purchaseOrderId: draft.purchaseOrderId ?? '',
    invoiceNumber: '', invoiceSeries: '1', invoiceKey: '', issueDate: hoje(), freight: '', otherCosts: '', discount: '', notes: ''
  })
  const [lines, setLines] = useState<LinhaDaNota[]>(draft.items.length ? draft.items : [linhaVazia()])
  const [installmentCount, setInstallmentCount] = useState(1)
  const [edited, setEdited] = useState<{ key: string; parts: Parcela[] }>({ key: '', parts: [] })
  const action = useAcao()

  const supplier = suppliers.find((s) => s.id === head.supplierId)
  const productsTotal = lines.reduce((sum, line) => sum + Number(line.quantity || 0) * lerDecimal(line.unitCost || '0'), 0)
  const total = Math.max(0, productsTotal + lerDecimal(head.freight || '0') + lerDecimal(head.otherCosts || '0') - lerDecimal(head.discount || '0'))
  const factor = productsTotal > 0 ? total / productsTotal : 1

  // As parcelas são sugeridas pelo prazo do fornecedor; o que a pessoa alterar vale até o total, a data ou a divisão mudarem.
  const suggested = sugerirParcelas(total, installmentCount, head.issueDate, supplier?.paymentTermsDays ?? 30)
  const suggestionKey = JSON.stringify(suggested)
  const installments = edited.key === suggestionKey ? edited.parts : suggested
  const setInstallment = (index: number, patch: Partial<Parcela>) =>
    setEdited({ key: suggestionKey, parts: installments.map((part, i) => i === index ? { ...part, ...patch } : part) })

  const setLine = (index: number, patch: Partial<LinhaDaNota>) => setLines((current) => current.map((line, i) => i === index ? { ...line, ...patch } : line))

  const save = async () => {
    const result = await action.run(() => notasApi.lancar({
      ...head,
      purchaseOrderId: head.purchaseOrderId || undefined,
      freight: lerDecimal(head.freight || '0'), otherCosts: lerDecimal(head.otherCosts || '0'), discount: lerDecimal(head.discount || '0'),
      items: lines.filter((line) => line.productId).map((line) => ({
        ...line, manufactureDate: line.manufactureDate || undefined, quantity: Number(line.quantity), unitCost: lerDecimal(line.unitCost)
      })),
      installments: installments.map((part) => ({ dueDate: part.dueDate, amount: lerDecimal(part.amount) }))
    }))
    if (result) onSaved()
  }

  return (
    <Modal open title="Lançar nota fiscal de entrada" onClose={onClose} size="xl" footer={<>
      <span className="me-auto small text-secondary">Produtos {formatarDinheiro(productsTotal)} · Total da nota <strong>{formatarDinheiro(total)}</strong></span>
      <button type="button" className="btn btn-outline-secondary" onClick={onClose}>Cancelar</button>
      <button type="button" className="btn btn-primary" onClick={() => void save()} disabled={action.busy}>{action.busy ? 'Lançando...' : 'Lançar nota e dar entrada'}</button>
    </>}>
      <MensagemDeErro message={action.error || factoryPrices.error} />
      <div className="form-grid">
        <Campo label="Fornecedor *" className="span-2">
          <select className="form-select" value={head.supplierId} onChange={(e) => setHead({ ...head, supplierId: e.target.value })} disabled={Boolean(draft.purchaseOrderId)}>
            {suppliers.map((s) => <option key={s.id} value={s.id}>{s.tradeName || s.legalName}</option>)}
          </select>
        </Campo>
        <Campo label="Número da NF *"><input className="form-control" value={head.invoiceNumber} onChange={(e) => setHead({ ...head, invoiceNumber: e.target.value.replace(/\D/g, '') })} /></Campo>
        <Campo label="Série"><input className="form-control" value={head.invoiceSeries} onChange={(e) => setHead({ ...head, invoiceSeries: e.target.value })} /></Campo>
        <Campo label="Emissão *"><input type="date" className="form-control" value={head.issueDate} onChange={(e) => setHead({ ...head, issueDate: e.target.value })} /></Campo>
        <Campo label="Chave de acesso (44 dígitos)" className="span-2"><input className="form-control" value={head.invoiceKey} onChange={(e) => setHead({ ...head, invoiceKey: e.target.value.replace(/\D/g, '').slice(0, 44) })} /></Campo>
        <Campo label="Frete (R$)"><input className="form-control" value={head.freight} onChange={(e) => setHead({ ...head, freight: e.target.value })} inputMode="decimal" /></Campo>
        <Campo label="Outras despesas (R$)"><input className="form-control" value={head.otherCosts} onChange={(e) => setHead({ ...head, otherCosts: e.target.value })} inputMode="decimal" /></Campo>
        <Campo label="Desconto (R$)"><input className="form-control" value={head.discount} onChange={(e) => setHead({ ...head, discount: e.target.value })} inputMode="decimal" /></Campo>
      </div>

      <h6 className="mt-2">Itens da nota</h6>
      <Tabela>
        <thead><tr><th style={{ minWidth: 240 }}>Produto</th><th>Lote</th><th>Validade</th><th>Fabricação</th><th style={{ width: 90 }}>Qtd.</th><th style={{ width: 120 }}>Custo un.</th><th className="num">Custo final</th><th /></tr></thead>
        <tbody>
          {lines.map((line, index) => (
            <tr key={index}>
              <td><SeletorDeProduto includeInactive value={line.productId} onChange={(productId, product) => setLine(index, { productId, unitCost: line.unitCost || (product?.lastCost ? escreverDecimal(product.lastCost) : '') })} /></td>
              <td><input className="form-control form-control-sm" value={line.lotNumber} onChange={(e) => setLine(index, { lotNumber: e.target.value.toUpperCase() })} /></td>
              <td><input type="date" className="form-control form-control-sm" value={line.expirationDate} onChange={(e) => setLine(index, { expirationDate: e.target.value })} /></td>
              <td><input type="date" className="form-control form-control-sm" value={line.manufactureDate} onChange={(e) => setLine(index, { manufactureDate: e.target.value })} /></td>
              <td><input type="number" min={1} className="form-control form-control-sm" value={line.quantity} onChange={(e) => setLine(index, { quantity: e.target.value })} /></td>
              <td>
                <input className="form-control form-control-sm" value={line.unitCost} onChange={(e) => setLine(index, { unitCost: e.target.value })} inputMode="decimal" />
                <AcimaDoPrecoFabrica cost={line.unitCost} ceiling={factoryPrices.data?.[line.productId]?.pf} />
              </td>
              <td className="num small">{line.unitCost ? formatarDinheiro(lerDecimal(line.unitCost) * factor) : '—'}</td>
              <td><button type="button" className="ui-icon-button" aria-label="Remover item" onClick={() => setLines(lines.length > 1 ? lines.filter((_, i) => i !== index) : [linhaVazia()])}><Trash2 size={16} /></button></td>
            </tr>
          ))}
        </tbody>
      </Tabela>
      <button type="button" className="btn btn-sm btn-outline-secondary mt-2" onClick={() => setLines([...lines, linhaVazia()])}><Plus size={14} />Adicionar item</button>
      <p className="small text-secondary mt-2">O custo final rateia frete, outras despesas e desconto proporcionalmente ao valor de cada item. É esse custo que vai para o lote e para o lucro das vendas.</p>

      <h6 className="mt-3">Pagamento</h6>
      <div className="d-flex gap-3 flex-wrap align-items-end">
        <Campo label="Parcelas" className="w-auto">
          <select className="form-select" value={installmentCount} onChange={(e) => setInstallmentCount(Number(e.target.value))}>
            {[1, 2, 3, 4, 5, 6].map((n) => <option key={n} value={n}>{n}x</option>)}
          </select>
        </Campo>
        {installments.map((part, index) => (
          <div key={index} className="d-flex gap-1 align-items-end">
            <Campo label={`Vencimento ${index + 1}`} className="w-auto"><input type="date" className="form-control" value={part.dueDate} onChange={(e) => setInstallment(index, { dueDate: e.target.value })} /></Campo>
            <Campo label="Valor" className="w-auto"><input className="form-control" style={{ width: 110 }} value={part.amount} onChange={(e) => setInstallment(index, { amount: e.target.value })} /></Campo>
          </div>
        ))}
      </div>
    </Modal>
  )
}

/** Aviso quando o custo digitado passa do Preço Fábrica da CMED, o máximo que o distribuidor pode cobrar. */
const AcimaDoPrecoFabrica = ({ cost, ceiling }: { cost: string; ceiling: number | undefined }) =>
  ceiling !== undefined && cost && lerDecimal(cost) > ceiling + 0.005
    ? <div className="over-ceiling" title="Preço Fábrica da lista da CMED">Acima do PF ({formatarDinheiro(ceiling)})</div>
    : null
