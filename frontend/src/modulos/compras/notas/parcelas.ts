import { emCentavos } from '@/comum/utils/centavos'
import { somarDias } from '@/comum/utils/datas'
import { escreverDecimal } from '@/comum/utils/formato'

/** Uma parcela como aparece nos campos. */
export interface Parcela { dueDate: string; amount: string }

/** Divide o total em parcelas iguais (a última fica com a sobra dos centavos), vencendo a cada prazo do fornecedor. */
export const sugerirParcelas = (total: number, quantidade: number, emissao: string, prazoEmDias: number): Parcela[] => {
  const centavos = emCentavos(total)
  const parte = Math.floor(centavos / quantidade)
  return Array.from({ length: quantidade }, (_, indice) => ({
    dueDate: emissao && somarDias(emissao, prazoEmDias * (indice + 1)),
    amount: escreverDecimal((indice === quantidade - 1 ? centavos - parte * (quantidade - 1) : parte) / 100, 2)
  }))
}
