import { useState } from 'react'
import { Campo, Carregando, Cartao, MensagemDeErro } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { formatarCnpj } from '@/comum/utils/formato'
import { empresaApi } from '../api'
import type { EmpresaRequest, EmpresaResponse } from '../tipos'

const camposDaEmpresa: Array<{ key: keyof EmpresaRequest; label: string; hint?: string; span?: boolean }> = [
  { key: 'legalName', label: 'Razão social', span: true }, { key: 'tradeName', label: 'Nome fantasia' }, { key: 'cnpj', label: 'CNPJ' },
  { key: 'stateRegistration', label: 'Inscrição estadual' }, { key: 'municipalRegistration', label: 'Inscrição municipal' },
  { key: 'addressStreet', label: 'Logradouro', span: true }, { key: 'addressNumber', label: 'Número' }, { key: 'addressDistrict', label: 'Bairro' },
  { key: 'city', label: 'Município' }, { key: 'cityIbgeCode', label: 'Código IBGE do município', hint: '7 dígitos (consulte no site do IBGE).' },
  { key: 'uf', label: 'UF' }, { key: 'zipCode', label: 'CEP' }, { key: 'phone', label: 'Telefone' },
  { key: 'afeNumber', label: 'AFE (ANVISA)' }, { key: 'technicalResponsibleName', label: 'Farmacêutico responsável técnico' },
  { key: 'technicalResponsibleCrf', label: 'CRF do responsável' }
]

/** Dados da farmácia e a configuração fiscal da NFC-e. */
export const AbaEmpresa = () => {
  const { data, loading, error } = useConsulta(() => empresaApi.buscar())
  if (!data) return loading ? <Carregando /> : <MensagemDeErro message={error} />
  return <FormularioDaEmpresa company={data} />
}

const FormularioDaEmpresa = ({ company }: { company: EmpresaResponse }) => {
  const [form, setForm] = useState<EmpresaRequest>({ ...company, cnpj: formatarCnpj(company.cnpj) })
  const [saved, setSaved] = useState(false)
  const action = useAcao()
  const set = (key: keyof EmpresaRequest, value: string) => { setSaved(false); setForm({ ...form, [key]: value }) }
  const save = async () => {
    const result = await action.run(() => empresaApi.atualizar(form))
    if (result) setSaved(true)
  }
  return (
    <>
      <MensagemDeErro message={action.error} />
      {saved && <div className="alert alert-success py-2 small">Dados salvos.</div>}
      <Cartao title="Dados da farmácia">
        <div className="form-grid">
          {camposDaEmpresa.map((field) => (
            <Campo key={field.key} label={field.label} hint={field.hint} className={field.span ? 'span-2' : ''}>
              <input className="form-control" value={form[field.key] ?? ''} onChange={(e) => set(field.key, e.target.value)} />
            </Campo>
          ))}
        </div>
      </Cartao>
      <Cartao title="Configuração fiscal (NFC-e)">
        <div className="callout info">Estes dados serão usados quando o emissor de NFC-e for integrado. Defina o regime com o contador.</div>
        <div className="form-grid">
          <Campo label="Regime tributário">
            <select className="form-select" value={form.taxRegime ?? ''} onChange={(e) => set('taxRegime', e.target.value)}>
              <option value="">Não definido</option><option value="simples_nacional">Simples Nacional</option>
              <option value="simples_excesso">Simples Nacional (excesso de sublimite)</option><option value="regime_normal">Regime normal</option>
            </select>
          </Campo>
          <Campo label="Ambiente">
            <select className="form-select" value={form.nfceEnvironment ?? 'homologacao'} onChange={(e) => set('nfceEnvironment', e.target.value)}>
              <option value="homologacao">Homologação (testes)</option><option value="producao">Produção</option>
            </select>
          </Campo>
          <Campo label="Série da NFC-e"><input type="number" min={1} className="form-control" value={form.nfceSeries ?? 1} onChange={(e) => set('nfceSeries', e.target.value)} /></Campo>
          <Campo label="Próximo número"><input type="number" min={1} className="form-control" value={form.nfceNextNumber ?? 1} onChange={(e) => set('nfceNextNumber', e.target.value)} /></Campo>
          <Campo label="Identificador do CSC" hint="O código CSC em si não é guardado aqui."><input className="form-control" value={form.nfceCscId ?? ''} onChange={(e) => set('nfceCscId', e.target.value)} /></Campo>
        </div>
      </Cartao>
      <div className="d-flex justify-content-end">
        <button type="button" className="btn btn-primary" onClick={() => void save()} disabled={action.busy}>{action.busy ? 'Salvando…' : 'Salvar alterações'}</button>
      </div>
    </>
  )
}
