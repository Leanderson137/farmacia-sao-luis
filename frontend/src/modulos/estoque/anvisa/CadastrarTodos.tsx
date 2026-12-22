import { useState } from 'react'
import { Campo, MensagemDeErro, Modal } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { formatarNumero } from '@/comum/utils/formato'
import { type CadastroEmMassaResponse, catalogoApi } from '@/modulos/anvisa'

/** Cadastra de uma vez todas as apresentações da lista, com estoque zero; tudo pode ser editado depois. */
export const CadastrarTodos = ({ total, hasPmc, onClose, onDone }: { total: number; hasPmc: boolean; onClose: () => void; onDone: () => void }) => {
  const [minimumStock, setMinimumStock] = useState('20')
  const [alertDays, setAlertDays] = useState('15')
  const [result, setResult] = useState<CadastroEmMassaResponse | null>(null)
  const action = useAcao()

  const submit = async () => {
    const summary = await action.run(() => catalogoApi.cadastrarTodos({
      minimumStock: Number(minimumStock), alertDaysBeforeExpiry: Number(alertDays)
    }))
    if (summary) { setResult(summary); onDone() }
  }

  return (
    <Modal open title="Cadastrar todos no estoque" onClose={onClose} footer={result
      ? <button type="button" className="btn btn-primary" onClick={onClose}>Fechar</button>
      : <>
        <button type="button" className="btn btn-outline-secondary" onClick={onClose}>Cancelar</button>
        <button type="button" className="btn btn-primary" onClick={() => void submit()} disabled={action.busy}>{action.busy ? 'Cadastrando…' : 'Cadastrar'}</button>
      </>}>
      <MensagemDeErro message={action.error} />
      {result ? (
        <div>
          <p className="mb-2"><strong>{formatarNumero(result.created)}</strong> produtos cadastrados com estoque zero, todos inativos até a primeira entrada.</p>
          {result.updatedPrices > 0 && <p className="mb-2">{formatarNumero(result.updatedPrices)} produtos já cadastrados tiveram o preço atualizado pela lista nova.</p>}
          {result.skippedDuplicatedBarcode > 0 && <p className="mb-2 small text-secondary">{formatarNumero(result.skippedDuplicatedBarcode)} apresentações ficaram de fora porque repetem um código de barras já cadastrado.</p>}
          <p className="mb-0 small text-secondary">O produto passa a ativo e aparece na venda quando você lança a nota de entrada em Compras.</p>
        </div>
      ) : (
        <>
          <p>
            Cada uma das {formatarNumero(total)} apresentações da lista vira um produto, já com nome, princípio ativo, fabricante,
            código de barras, registro, tarja, receita e categoria. Nenhuma quantidade é lançada.
          </p>
          <div className="form-grid">
            <Campo label="Estoque mínimo"><input type="number" min={0} className="form-control" value={minimumStock} onChange={(e) => setMinimumStock(e.target.value)} /></Campo>
            <Campo label="Alerta de validade (dias)"><input type="number" min={1} className="form-control" value={alertDays} onChange={(e) => setAlertDays(e.target.value)} /></Campo>
          </div>
          <div className="callout info mt-1">
            {hasPmc
              ? 'Preço de venda: o PMC (preço máximo ao consumidor) da lista.'
              : 'Preço de venda: o preço máximo da lista. Esta lista (PMVG) não traz o PMC, então é usado o Preço Fábrica, o maior preço máximo que ela tem. Ao importar a lista PMC, rode de novo: os preços que você não alterou passam para o PMC.'}
          </div>
          <p className="mt-2 mb-0">Todos entram <strong>inativos</strong>: não aparecem na venda. Cada produto fica ativo sozinho na primeira nota de entrada lançada em Compras.</p>
          <p className="small text-secondary mt-2 mb-0">Produtos já cadastrados não são duplicados. Tudo pode ser alterado depois, produto a produto.</p>
        </>
      )}
    </Modal>
  )
}
