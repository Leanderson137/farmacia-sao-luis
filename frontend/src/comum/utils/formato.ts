export const formatarDinheiro = (value: number | string | null | undefined): string =>
  Number(value ?? 0).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })

export const formatarDinheiroCurto = (value: number): string =>
  value >= 1_000_000 ? `R$ ${formatarNumero(value / 1_000_000, 2)} mi` : value >= 10_000 ? `R$ ${formatarNumero(value / 1_000, 1)} mil` : formatarDinheiro(value)

export const formatarNumero = (value: number | string | null | undefined, digits = 0): string =>
  Number(value ?? 0).toLocaleString('pt-BR', { minimumFractionDigits: digits, maximumFractionDigits: digits })

export const formatarPorcentagem = (value: number | null | undefined): string => `${formatarNumero(value ?? 0, 1)}%`

/** Data "AAAA-MM-DD" sem conversão de fuso. */
export const formatarData = (value: string | null | undefined): string => {
  if (!value) return '—'
  const iso = value.slice(0, 10)
  if (/^\d{4}-\d{2}-\d{2}$/.test(iso) && value.length <= 10) return iso.split('-').reverse().join('/')
  return new Date(value).toLocaleDateString('pt-BR')
}

export const formatarDataHora = (value: string | null | undefined): string =>
  value ? new Date(value).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' }) : '—'

export const formatarCnpj = (value: string | null | undefined): string => {
  const d = (value ?? '').replace(/\D/g, '')
  return d.length === 14 ? `${d.slice(0, 2)}.${d.slice(2, 5)}.${d.slice(5, 8)}/${d.slice(8, 12)}-${d.slice(12)}` : value ?? ''
}

/** Converte "1.234,56" ou "1234.56" em número. */
export const lerDecimal = (value: string | number): number => {
  if (typeof value === 'number') return value
  const raw = value.trim()
  if (!raw) return 0
  const parsed = /^-?\d+(\.\d+)?$/.test(raw) ? Number(raw) : Number(raw.replace(/\./g, '').replace(',', '.'))
  return Number.isFinite(parsed) ? parsed : 0
}

/** O contrário de lerDecimal: o número como a pessoa digitaria num campo ("12,5"). Sem valor, campo vazio. */
export const escreverDecimal = (value: number | null | undefined, casas?: number): string =>
  value === null || value === undefined ? '' : (casas === undefined ? String(value) : value.toFixed(casas)).replace('.', ',')
