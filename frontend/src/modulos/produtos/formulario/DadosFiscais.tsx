import { Campo } from '@/comum/componentes'
import type { CampoDoFormulario } from './dados'

/** NCM, CEST e origem, para a nota fiscal. */
export const DadosFiscais = ({ form, set }: CampoDoFormulario) => (
    <>
      <div className="callout info">
        O perfil tributário completo (CST/CSOSN, CFOP, alíquotas e IBS/CBS) depende do regime da farmácia e será configurado com o contador junto com a emissão da NFC-e.
      </div>
      <div className="form-grid">
        <Campo label="NCM" hint="8 dígitos."><input className="form-control" value={form.ncm} onChange={(e) => set('ncm', e.target.value.replace(/\D/g, ''))} maxLength={8} inputMode="numeric" /></Campo>
        <Campo label="CEST" hint="7 dígitos."><input className="form-control" value={form.cest} onChange={(e) => set('cest', e.target.value.replace(/\D/g, ''))} maxLength={7} inputMode="numeric" /></Campo>
        <Campo label="Origem da mercadoria">
          <select className="form-select" value={form.taxOrigin} onChange={(e) => set('taxOrigin', e.target.value)}>
            <option value="">Não informada</option>
            <option value="0">0 - Nacional</option>
            <option value="1">1 - Estrangeira (importação direta)</option>
            <option value="2">2 - Estrangeira (mercado interno)</option>
            {[3, 4, 5, 6, 7, 8].map((code) => <option key={code} value={code}>{code}</option>)}
          </select>
        </Campo>
      </div>
    </>
)
