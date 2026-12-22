import { useState } from 'react'
import { Campo, Cartao, MensagemDeErro } from '@/comum/componentes'
import { useAcao } from '@/comum/hooks/useAcao'
import { backupsApi } from '../api'
import type { BackupConfigResponse } from '../tipos'

const camposDaConfiguracao = (settings: BackupConfigResponse) => ({
  folder: settings.folderIsDefault ? '' : settings.folder, automatic: settings.automatic, dailyTime: settings.dailyTime,
  keepCount: String(settings.keepCount), password: '', confirmPassword: '', removePassword: false
})
type CamposDaConfiguracao = ReturnType<typeof camposDaConfiguracao>

/** Onde salvar, quando fazer o automático, quantos manter e a senha. */
export const ConfiguracaoDoBackup = ({ settings, onSaved }: { settings: BackupConfigResponse; onSaved: () => void }) => {
  const [form, setForm] = useState(() => camposDaConfiguracao(settings))
  const [saved, setSaved] = useState(false)
  const action = useAcao()

  const set = <K extends keyof CamposDaConfiguracao>(key: K, value: CamposDaConfiguracao[K]) => { setSaved(false); setForm((current) => ({ ...current, [key]: value })) }
  const save = async () => {
    if (form.password && form.password !== form.confirmPassword) {
      action.setError('A confirmação não é igual à senha.')
      return
    }
    const result = await action.run(() => backupsApi.configurar({
      folder: form.folder, automatic: form.automatic, dailyTime: form.dailyTime, keepCount: Number(form.keepCount),
      password: form.removePassword ? null : form.password || null, removePassword: form.removePassword
    }))
    if (result) { setForm(camposDaConfiguracao(result)); setSaved(true); onSaved() }
  }

  return (
    <Cartao title="Configuração">
      <MensagemDeErro message={action.error} />
      {saved && <div className="alert alert-success py-2 small">Configuração salva.</div>}
      <div className="form-grid">
        <Campo label="Pasta dos backups" className="span-2"
          hint={<>Em branco usa a pasta padrão{settings.folderIsDefault ? <>: <strong>{settings.folder}</strong></> : ''}. Escolha uma pasta do Google Drive ou do OneDrive para ter uma cópia na nuvem.</>}>
          <input className="form-control" value={form.folder} onChange={(e) => set('folder', e.target.value)} placeholder="Ex.: G:\Meu Drive\Backups Farmácia" />
        </Campo>
        <Campo label="Horário do automático" hint="Se o computador estiver desligado nesse horário, o backup é feito quando o sistema for ligado.">
          <input type="time" className="form-control" value={form.dailyTime} onChange={(e) => set('dailyTime', e.target.value)} disabled={!form.automatic} />
        </Campo>
        <Campo label="Manter os últimos" hint="Backups automáticos. Os mais antigos são apagados.">
          <div className="input-group">
            <input type="number" min={1} max={365} className="form-control" value={form.keepCount} onChange={(e) => set('keepCount', e.target.value)} />
            <span className="input-group-text">backups</span>
          </div>
        </Campo>
      </div>
      <div className="form-grid">
        <Campo label={settings.hasPassword ? 'Nova senha' : 'Senha dos backups'}
          hint={settings.hasPassword ? 'Em branco mantém a senha atual.' : 'Mínimo de 6 caracteres.'}>
          <input type="password" className="form-control" autoComplete="new-password" value={form.password}
            onChange={(e) => set('password', e.target.value)} disabled={form.removePassword} />
        </Campo>
        <Campo label="Confirme a senha">
          <input type="password" className="form-control" autoComplete="new-password" value={form.confirmPassword}
            onChange={(e) => set('confirmPassword', e.target.value)} disabled={form.removePassword || !form.password} />
        </Campo>
      </div>
      <div className="callout info">
        Anote a senha num lugar seguro, fora deste computador. Sem ela, não é possível restaurar os backups em outro computador.
      </div>
      <div className="d-flex flex-wrap gap-4 mb-3">
        <label className="form-check">
          <input type="checkbox" className="form-check-input" checked={form.automatic} onChange={(e) => set('automatic', e.target.checked)} />
          <span className="form-check-label">Backup automático todo dia</span>
        </label>
        {settings.hasPassword && (
          <label className="form-check">
            <input type="checkbox" className="form-check-input" checked={form.removePassword} onChange={(e) => set('removePassword', e.target.checked)} />
            <span className="form-check-label">Tirar a senha dos próximos backups</span>
          </label>
        )}
      </div>
      <div className="d-flex justify-content-end">
        <button type="button" className="btn btn-primary" onClick={() => void save()} disabled={action.busy}>{action.busy ? 'Salvando…' : 'Salvar configuração'}</button>
      </div>
    </Cartao>
  )
}
