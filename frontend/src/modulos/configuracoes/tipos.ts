import type { Esquemas, Filtro } from '@/comum/api/contrato'

/** Tipos da API de configurações: empresa, notas fiscais e backup. */
export type EmpresaResponse = Esquemas['EmpresaResponse']
export type EmpresaRequest = Esquemas['EmpresaRequest']
export type BackupArquivoResponse = Esquemas['BackupArquivoResponse']
export type BackupConfigResponse = Esquemas['BackupConfigResponse']
export type BackupConfigRequest = Esquemas['BackupConfigRequest']
export type RestauracaoRequest = Esquemas['RestauracaoRequest']

export type NotaFiscalFiltro = Filtro<'/settings/fiscal-documents'>
