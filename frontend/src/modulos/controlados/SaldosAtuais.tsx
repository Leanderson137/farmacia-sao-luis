import { Download } from 'lucide-react'
import { Carregando, Cartao, MensagemDeErro, Tabela, Vazio } from '@/comum/componentes'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { baixarCsv } from '@/comum/utils/csv'
import { formatarData } from '@/comum/utils/formato'
import { controladosApi } from './api'

export const SaldosAtuais = () => {
  const { data, loading, error } = useConsulta(() => controladosApi.saldos())
  return (
    <>
      <MensagemDeErro message={error} />
      <Cartao flush actions={<button type="button" className="btn btn-sm btn-outline-secondary" disabled={!data?.length} onClick={() => baixarCsv('saldos_controlados.csv', [
        { key: 'productName', label: 'Produto' }, { key: 'activeIngredient', label: 'Substância' }, { key: 'controlList', label: 'Lista' },
        { key: 'anvisaRegistration', label: 'Registro MS' }, { key: 'lotNumber', label: 'Lote' }, { key: 'expirationDate', label: 'Validade' }, { key: 'quantity', label: 'Quantidade' }
      ], data ?? [])}><Download size={14} /></button>} title="Saldo por lote (base para o inventário do SNGPC)">
        {loading && !data ? <Carregando /> : (data ?? []).length === 0 ? <Vazio>Nenhum controlado em estoque.</Vazio> : (
          <Tabela>
            <thead><tr><th>Produto</th><th>Substância</th><th>Lista</th><th>Registro MS</th><th>Lote</th><th>Validade</th><th className="num">Quantidade</th></tr></thead>
            <tbody>
              {(data ?? []).map((r, index) => (
                <tr key={index}><td>{r.productName}</td><td className="muted">{r.activeIngredient ?? '—'}</td><td>{r.controlList}</td><td className="muted">{r.anvisaRegistration ?? <span className="text-danger">não informado</span>}</td><td>{r.lotNumber}</td><td>{formatarData(r.expirationDate)}</td><td className="num">{r.quantity}</td></tr>
              ))}
            </tbody>
          </Tabela>
        )}
      </Cartao>
    </>
  )
}
