import type { Esquemas } from '@/comum/api/contrato'

export type CurvaAbcResponse = Esquemas['CurvaAbcResponse']

/** Período de um relatório, em datas "AAAA-MM-DD". */
export type Periodo = { start: string; end: string }
