import { Download, RotateCcw, Trash2 } from 'lucide-react'
import { Selo, Tabela } from '@/comum/componentes'
import { formatarDataHora } from '@/comum/utils/formato'
import { backupsApi } from '../api'
import type { BackupArquivoResponse } from '../tipos'

const tiposDeBackup: Record<string, string> = {
  manual: 'Manual', automatic: 'Automático', before_restore: 'Antes de restaurar', uploaded: 'Enviado'
}

const coresDosTipos: Record<string, 'blue' | 'gray' | 'yellow' | 'purple'> = {
  manual: 'blue', automatic: 'gray', before_restore: 'yellow', uploaded: 'purple'
}

const tamanhoDoArquivo = (bytes: number): string => bytes >= 1024 * 1024
  ? `${(bytes / 1024 / 1024).toLocaleString('pt-BR', { maximumFractionDigits: 1 })} MB`
  : `${Math.max(1, Math.round(bytes / 1024)).toLocaleString('pt-BR')} KB`

/** Os arquivos da pasta de backups: baixar, restaurar ou apagar. */
export const ListaDeBackups = ({ files, busy, onRestore, onRemove }: {
  files: BackupArquivoResponse[]; busy: boolean; onRestore: (file: BackupArquivoResponse) => void; onRemove: (file: BackupArquivoResponse) => void
}) => (
  <Tabela>
    <thead><tr><th>Feito em</th><th>Tipo</th><th className="num">Tamanho</th><th>Proteção</th><th className="text-end">Ações</th></tr></thead>
    <tbody>
      {files.map((file) => (
        <tr key={file.name}>
          <td className="fw-medium">{formatarDataHora(file.createdAt)}</td>
          <td><Selo tone={coresDosTipos[file.kind]}>{tiposDeBackup[file.kind] ?? file.kind}</Selo></td>
          <td className="num">{tamanhoDoArquivo(file.size)}</td>
          <td className="muted">{file.isProtected ? 'Com senha' : 'Sem senha'}</td>
          <td className="text-end text-nowrap">
            <a className="btn btn-sm btn-outline-secondary" href={backupsApi.enderecoDoArquivo(file.name)} download={file.name} title="Baixar o arquivo">
              <Download size={14} />Baixar
            </a>{' '}
            <button type="button" className="btn btn-sm btn-outline-primary" onClick={() => onRestore(file)} disabled={busy}>
              <RotateCcw size={14} />Restaurar
            </button>{' '}
            <button type="button" className="btn btn-sm btn-outline-danger" aria-label={`Apagar o backup de ${formatarDataHora(file.createdAt)}`}
              onClick={() => onRemove(file)} disabled={busy}>
              <Trash2 size={14} />
            </button>
          </td>
        </tr>
      ))}
    </tbody>
  </Tabela>
)
