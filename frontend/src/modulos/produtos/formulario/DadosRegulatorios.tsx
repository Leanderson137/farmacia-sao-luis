import { Campo } from '@/comum/componentes'
import type { CampoDoFormulario } from './dados'

/** Registro, tarja, controle especial e exigência de receita. */
export const DadosRegulatorios = ({ form, set }: CampoDoFormulario) => {
  const controlled = Boolean(form.controlList)
  return (
    <>
      <div className="form-grid">
        <Campo label="Registro na ANVISA"><input className="form-control" value={form.anvisaRegistration} onChange={(e) => set('anvisaRegistration', e.target.value)} maxLength={20} /></Campo>
        <Campo label="Tipo">
          <select className="form-select" value={form.drugType} onChange={(e) => set('drugType', e.target.value)}>
            <option value="">Não informado</option><option value="referencia">Referência</option>
            <option value="generico">Genérico</option><option value="similar">Similar</option>
            <option value="nao_medicamento">Não é medicamento</option>
          </select>
        </Campo>
        <Campo label="Tarja">
          <select className="form-select" value={form.tarja} onChange={(e) => set('tarja', e.target.value)}>
            <option value="">Não informada</option><option value="sem_tarja">Sem tarja (MIP)</option>
            <option value="vermelha">Vermelha</option><option value="preta">Preta</option>
          </select>
        </Campo>
        <Campo label="Controle especial" hint="Portaria 344/98 ou antimicrobiano (RDC 471/2021).">
          <select className="form-select" value={form.controlList} onChange={(e) => set('controlList', e.target.value)}>
            <option value="">Não controlado</option>
            {['A1', 'A2', 'A3', 'B1', 'B2', 'C1', 'C2', 'C3', 'C4', 'C5'].map((list) => <option key={list} value={list}>Lista {list}</option>)}
            <option value="ANTIMICROBIANO">Antimicrobiano</option>
          </select>
        </Campo>
      </div>
      <div className="form-check mb-2">
        <input id="rx-required" type="checkbox" className="form-check-input" checked={controlled || form.requiresPrescription}
          disabled={controlled} onChange={(e) => set('requiresPrescription', e.target.checked)} />
        <label htmlFor="rx-required" className="form-check-label">Venda sob prescrição médica</label>
      </div>
      <div className="form-check">
        <input id="rx-retained" type="checkbox" className="form-check-input" checked={controlled || form.retainsPrescription}
          disabled={controlled} onChange={(e) => set('retainsPrescription', e.target.checked)} />
        <label htmlFor="rx-retained" className="form-check-label">Retém a receita (o PDV pede os dados da receita)</label>
      </div>
      {controlled && <div className="callout info mt-3 mb-0">Produtos controlados sempre exigem e retêm receita, e entram no livro de controlados.</div>}
    </>
  )
}
