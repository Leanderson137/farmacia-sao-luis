import { DatabaseBackup, HardDrive, ShieldAlert, ShieldCheck } from 'lucide-react'
import { Indicador } from '@/comum/componentes'
import { formatarDataHora } from '@/comum/utils/formato'
import type { BackupConfigResponse } from '../tipos'

/** Avisos (sem pg_dump, falha, sem senha) e os números do backup automático. */
export const SituacaoDoBackup = ({ settings, count }: { settings: BackupConfigResponse; count: number }) => (
  <>
    {!settings.tools && (
      <div className="callout danger">
        Não encontrei o pg_dump, programa do PostgreSQL que gera o backup. Ele fica na pasta “bin” do PostgreSQL
        (ex.: C:\Program Files\PostgreSQL\18\bin). Indique essa pasta em <code>PG_BIN</code> no arquivo backend/.env e ligue o sistema de novo.
      </div>
    )}
    {settings.lastStatus === 'error' && (
      <div className="callout danger">O último backup automático falhou: {settings.lastMessage} O sistema tenta de novo em uma hora.</div>
    )}
    {!settings.hasPassword && (
      <div className="callout warning">
        Os backups estão sem senha. Eles têm CPF de clientes e dados de receitas; defina uma senha na configuração abaixo,
        principalmente se a pasta for sincronizada com a nuvem.
      </div>
    )}

    <div className="stat-grid">
      <Indicador label="Último backup automático" icon={DatabaseBackup} tone={settings.lastStatus === 'error' ? 'red' : settings.lastAutomaticAt ? 'green' : 'gray'}
        value={settings.lastAutomaticAt ? formatarDataHora(settings.lastAutomaticAt) : 'Ainda não feito'} />
      <Indicador label="Próximo automático" tone="blue"
        value={!settings.automatic ? 'Desligado' : settings.nextAutomaticAt ? formatarDataHora(settings.nextAutomaticAt) : '—'}
        hint={settings.automatic ? `Todo dia às ${settings.dailyTime}, ou ao ligar o sistema se ele estava desligado` : undefined} />
      <Indicador label="Proteção" icon={settings.hasPassword ? ShieldCheck : ShieldAlert} tone={settings.hasPassword ? 'green' : 'yellow'}
        value={settings.hasPassword ? 'Com senha' : 'Sem senha'} />
      <Indicador label="Backups na pasta" icon={HardDrive} tone="gray" value={count}
        hint={`Mantém os ${settings.keepCount} automáticos mais novos`} />
    </div>
  </>
)
