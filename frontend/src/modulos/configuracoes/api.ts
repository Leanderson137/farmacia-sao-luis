import { api, endereco } from '@/comum/api/cliente'
import type { BackupConfigRequest, EmpresaRequest, NotaFiscalFiltro, RestauracaoRequest } from './tipos'

export const empresaApi = {
  buscar: () => api.get('/settings/company'),
  atualizar: (dados: EmpresaRequest) => api.put('/settings/company', dados)
}

export const notasFiscaisApi = {
  listar: (filtro: NotaFiscalFiltro = {}) => api.get('/settings/fiscal-documents', { filtro })
}

export const backupsApi = {
  listar: () => api.get('/backups'),
  configurar: (dados: BackupConfigRequest) => api.put('/backups/settings', dados),
  fazerAgora: () => api.acionar('/backups'),
  enviar: (arquivo: File) => api.enviarArquivo('/backups/upload', arquivo),
  restaurar: (nome: string, dados: RestauracaoRequest) => api.post('/backups/{nome}/restore', dados, { caminho: { nome } }),
  apagar: (nome: string) => api.delete('/backups/{nome}', { caminho: { nome } }),
  /** Endereço para baixar o arquivo (o navegador salva em Downloads). */
  enderecoDoArquivo: (nome: string) => endereco('/backups/{nome}/file', { caminho: { nome } })
}
