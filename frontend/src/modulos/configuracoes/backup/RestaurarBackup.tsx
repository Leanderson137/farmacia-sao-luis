import { useState } from 'react'
import { RotateCcw } from 'lucide-react'
import { Campo, MensagemDeErro, Modal } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { formatarDataHora } from '@/comum/utils/formato'
import { backupsApi } from '../api'
import type { BackupArquivoResponse } from '../tipos'

/** Restaurar troca todos os dados atuais pelos do backup; antes, o sistema salva um backup dos dados atuais. */
export const RestaurarBackup = ({ file, onClose, onRestored }: { file: BackupArquivoResponse; onClose: () => void; onRestored: (message: string) => void }) => {
  const [confirmation, setConfirmation] = useState('')
  const [password, setPassword] = useState('')
  const action = useAcao()
  const restore = async () => {
    const result = await action.run(() => backupsApi.restaurar(file.name, { confirmation, password: password || null }))
    if (result) onRestored(result.message)
  }

  return (
    <Modal open title="Restaurar backup" onClose={action.busy ? () => undefined : onClose} footer={<>
      <button type="button" className="btn btn-outline-secondary" onClick={onClose} disabled={action.busy}>Cancelar</button>
      <button type="button" className="btn btn-danger" onClick={() => void restore()} disabled={action.busy || confirmation !== 'RESTAURAR'}>
        <RotateCcw size={16} />{action.busy ? 'Restaurando… não feche o sistema' : 'Restaurar backup'}
      </button>
    </>}>
      <MensagemDeErro message={action.error} />
      <div className="callout danger">
        Todos os dados atuais do sistema serão trocados pelos do backup de <strong>{formatarDataHora(file.createdAt)}</strong>.
        O que foi registrado depois disso deixa de aparecer. Antes de restaurar, o sistema salva um backup dos dados atuais,
        que aparece na lista como “Antes de restaurar”.
      </div>
      {file.isProtected && (
        <Campo label="Senha do backup" hint="Só se este backup foi feito com uma senha diferente da configurada (por exemplo, em outro computador).">
          <input type="password" className="form-control" autoComplete="off" value={password} onChange={(e) => setPassword(e.target.value)} />
        </Campo>
      )}
      <Campo label="Para confirmar, digite RESTAURAR">
        <input className="form-control" value={confirmation} onChange={(e) => setConfirmation(e.target.value.toUpperCase())} autoComplete="off" />
      </Campo>
    </Modal>
  )
}
