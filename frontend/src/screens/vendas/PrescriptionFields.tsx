import { prescriptionTypeLabels } from '@/utils/format'

export interface PrescriptionForm {
  [key: string]: string
  prescriptionType: string
  prescriptionNumber: string
  issueDate: string
  prescriberName: string
  prescriberCouncil: string
  prescriberCouncilNumber: string
  prescriberUf: string
  patientName: string
  buyerName: string
  buyerDocumentType: string
  buyerDocument: string
  buyerAddress: string
  buyerPhone: string
}

export const emptyPrescription: PrescriptionForm = {
  prescriptionType: 'controle_especial', prescriptionNumber: '', issueDate: '', prescriberName: '', prescriberCouncil: 'CRM',
  prescriberCouncilNumber: '', prescriberUf: 'CE', patientName: '', buyerName: '', buyerDocumentType: 'RG', buyerDocument: '',
  buyerAddress: '', buyerPhone: ''
}

/** Dados da receita retida (controlados e antimicrobianos), exigidos no livro de registro. */
const PrescriptionFields = ({ value, onChange, productNames, disabled }: {
  value: PrescriptionForm; onChange: (value: PrescriptionForm) => void; productNames: string[]; disabled?: boolean
}) => {
  const set = (key: keyof PrescriptionForm, next: string) => onChange({ ...value, [key]: next })
  const input = (key: keyof PrescriptionForm, label: string, props: Record<string, unknown> = {}, col = 'col-6') => (
    <div className={col}>
      <label className="form-label small mb-1" htmlFor={`rx-${String(key)}`}>{label}</label>
      <input id={`rx-${String(key)}`} className="form-control form-control-sm" value={value[key]} onChange={(event) => set(key, event.target.value)} disabled={disabled} {...props} />
    </div>
  )
  return (
    <fieldset className="border rounded p-2">
      <legend className="float-none w-auto px-1 fs-6 mb-0">Receita retida</legend>
      <small className="text-secondary d-block mb-2">Obrigatória para: {productNames.join(', ')}</small>
      <div className="row g-2">
        <div className="col-12">
          <label className="form-label small mb-1" htmlFor="rx-type">Tipo de receita</label>
          <select id="rx-type" className="form-select form-select-sm" value={value.prescriptionType} onChange={(event) => set('prescriptionType', event.target.value)} disabled={disabled}>
            {Object.entries(prescriptionTypeLabels).map(([key, label]) => <option key={key} value={key}>{label}</option>)}
          </select>
        </div>
        {input('prescriptionNumber', 'Nº da notificação')}
        {input('issueDate', 'Data da receita', { type: 'date' })}
        {input('prescriberName', 'Prescritor', {}, 'col-12')}
        <div className="col-4">
          <label className="form-label small mb-1" htmlFor="rx-council">Conselho</label>
          <select id="rx-council" className="form-select form-select-sm" value={value.prescriberCouncil} onChange={(event) => set('prescriberCouncil', event.target.value)} disabled={disabled}>
            {['CRM', 'CRO', 'CRMV', 'COREN', 'OUTRO'].map((council) => <option key={council} value={council}>{council}</option>)}
          </select>
        </div>
        <div className="col-5">
          <label className="form-label small mb-1" htmlFor="rx-council-number">Número</label>
          <input id="rx-council-number" className="form-control form-control-sm" value={value.prescriberCouncilNumber} onChange={(event) => set('prescriberCouncilNumber', event.target.value)} disabled={disabled} />
        </div>
        <div className="col-3">
          <label className="form-label small mb-1" htmlFor="rx-uf">UF</label>
          <input id="rx-uf" className="form-control form-control-sm" value={value.prescriberUf} maxLength={2} onChange={(event) => set('prescriberUf', event.target.value.toUpperCase())} disabled={disabled} />
        </div>
        {input('patientName', 'Paciente', {}, 'col-12')}
        {input('buyerName', 'Comprador (quem retira)', {}, 'col-12')}
        <div className="col-4">
          <label className="form-label small mb-1" htmlFor="rx-doc-type">Documento</label>
          <select id="rx-doc-type" className="form-select form-select-sm" value={value.buyerDocumentType} onChange={(event) => set('buyerDocumentType', event.target.value)} disabled={disabled}>
            {['RG', 'CPF', 'CNH', 'PASSAPORTE', 'OUTRO'].map((doc) => <option key={doc} value={doc}>{doc}</option>)}
          </select>
        </div>
        <div className="col-8">
          <label className="form-label small mb-1" htmlFor="rx-doc">Número do documento</label>
          <input id="rx-doc" className="form-control form-control-sm" value={value.buyerDocument} onChange={(event) => set('buyerDocument', event.target.value)} disabled={disabled} />
        </div>
        {input('buyerPhone', 'Telefone do comprador')}
        {input('buyerAddress', 'Endereço do comprador')}
      </div>
    </fieldset>
  )
}

export default PrescriptionFields
