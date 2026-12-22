import { useRef, useState } from 'react'
import { DatabaseBackup, Upload } from 'lucide-react'
import { BarraDaSecao, Carregando, Cartao, MensagemDeErro, Modal, Vazio } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { useConsulta } from '@/comum/hooks/useConsulta'
import { formatarDataHora } from '@/comum/utils/formato'
import { backupsApi } from '../api'
import type { BackupArquivoResponse } from '../tipos'
import { ConfiguracaoDoBackup } from './ConfiguracaoDoBackup'
import { ListaDeBackups } from './ListaDeBackups'
import { RestaurarBackup } from './RestaurarBackup'
import { SituacaoDoBackup } from './SituacaoDoBackup'

/**
 * Backup do banco: tudo do sistema (vendas, estoque, financeiro, clientes, controlados) num arquivo.
 * Automático uma vez por dia; pode ser feito na hora, baixado, enviado de outro computador e restaurado.
 */
export const AbaBackup = () => {
  const { data, loading, error, reload } = useConsulta(() => backupsApi.listar())
  const action = useAcao()
  const [notice, setNotice] = useState('')
  const [restoring, setRestoring] = useState<BackupArquivoResponse | null>(null)
  const [removing, setRemoving] = useState<BackupArquivoResponse | null>(null)
  const [restored, setRestored] = useState('')
  const uploadRef = useRef<HTMLInputElement>(null)

  if (!data) return loading ? <Carregando /> : <MensagemDeErro message={error} />
  const settings = data.settings
  const files = data.files

  const createNow = async () => {
    setNotice('')
    const file = await action.run(() => backupsApi.fazerAgora())
    if (file) { setNotice(`Backup salvo: ${file.name}`); void reload() }
  }
  const upload = async (file: File | undefined) => {
    if (!file) return
    setNotice('')
    const saved = await action.run(() => backupsApi.enviar(file))
    if (uploadRef.current) uploadRef.current.value = ''
    if (saved) { setNotice('Arquivo guardado na pasta de backups. Agora você pode restaurá-lo pela lista.'); void reload() }
  }
  const remove = async () => {
    if (!removing) return
    const result = await action.run(() => backupsApi.apagar(removing.name))
    if (result) { setRemoving(null); setNotice(result.message); void reload() }
  }

  return (
    <>
      <BarraDaSecao
        hint="O backup guarda tudo o que está no sistema num arquivo: vendas, estoque, financeiro, clientes e o livro de controlados."
        actions={(
          <button type="button" className="btn btn-primary" onClick={() => void createNow()} disabled={action.busy || !settings.tools}>
            <DatabaseBackup size={16} />{action.busy ? 'Aguarde…' : 'Fazer backup agora'}
          </button>
        )}
      />
      <MensagemDeErro message={error || (restoring || removing ? '' : action.error)} />
      {notice && <div className="alert alert-success py-2 small">{notice}</div>}
      {restored && (
        <div className="alert alert-success py-2 small d-flex align-items-center gap-3 flex-wrap">
          <span className="me-auto">{restored}</span>
          <button type="button" className="btn btn-sm btn-success" onClick={() => window.location.reload()}>Recarregar o sistema</button>
        </div>
      )}
      <SituacaoDoBackup settings={settings} count={files.length} />

      <Cartao title="Backups salvos" flush actions={(
        <>
          <input ref={uploadRef} type="file" accept=".backup" className="d-none" onChange={(e) => void upload(e.target.files?.[0])} />
          <button type="button" className="btn btn-sm btn-outline-secondary" onClick={() => uploadRef.current?.click()} disabled={action.busy}>
            <Upload size={14} />Enviar um backup
          </button>
        </>
      )}>
        {files.length === 0 ? <Vazio>Nenhum backup nesta pasta ainda.</Vazio> : (
          <ListaDeBackups files={files} busy={action.busy}
            onRestore={(file) => { action.setError(''); setRestoring(file) }} onRemove={(file) => { action.setError(''); setRemoving(file) }} />
        )}
      </Cartao>

      <ConfiguracaoDoBackup key={restored} settings={settings} onSaved={() => void reload()} />

      {restoring && (
        <RestaurarBackup file={restoring} onClose={() => setRestoring(null)}
        onRestored={(message) => { setRestoring(null); setNotice(''); setRestored(message); void reload() }} />
      )}

      <Modal open={Boolean(removing)} title="Apagar backup" onClose={() => setRemoving(null)} footer={<>
        <button type="button" className="btn btn-outline-secondary" onClick={() => setRemoving(null)}>Cancelar</button>
        <button type="button" className="btn btn-danger" onClick={() => void remove()} disabled={action.busy}>Apagar backup</button>
      </>}>
        <MensagemDeErro message={action.error} />
        <p className="mb-0">O backup de <strong>{removing ? formatarDataHora(removing.createdAt) : ''}</strong> será apagado da pasta. Esta ação não pode ser desfeita.</p>
      </Modal>
    </>
  )
}
