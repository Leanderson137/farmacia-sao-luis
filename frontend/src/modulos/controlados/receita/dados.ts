export interface DadosDaReceita {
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

export const receitaVazia: DadosDaReceita = {
  prescriptionType: 'controle_especial', prescriptionNumber: '', issueDate: '', prescriberName: '', prescriberCouncil: 'CRM',
  prescriberCouncilNumber: '', prescriberUf: 'CE', patientName: '', buyerName: '', buyerDocumentType: 'RG', buyerDocument: '',
  buyerAddress: '', buyerPhone: ''
}

export const faltaNaReceita = (rx: DadosDaReceita): string | null => {
  const required: Array<[keyof DadosDaReceita, string]> = [
    ['issueDate', 'a data da receita'], ['prescriberName', 'o nome do prescritor'], ['prescriberCouncilNumber', 'o número do conselho'],
    ['prescriberUf', 'a UF do conselho'], ['patientName', 'o nome do paciente'], ['buyerName', 'o nome do comprador'], ['buyerDocument', 'o documento do comprador']
  ]
  const missing = required.find(([key]) => !String(rx[key] ?? '').trim())
  return missing ? `Preencha ${missing[1]}.` : null
}
