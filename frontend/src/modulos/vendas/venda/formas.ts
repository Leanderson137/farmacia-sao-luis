import { Banknote, CreditCard, QrCode, Wallet } from 'lucide-react'

export type FormaDePagamento = 'dinheiro' | 'pix' | 'debito' | 'credito'

export const formas: Array<{ value: FormaDePagamento; label: string; icon: typeof Banknote }> = [
  { value: 'dinheiro', label: 'Dinheiro', icon: Banknote }, { value: 'pix', label: 'Pix', icon: QrCode },
  { value: 'debito', label: 'Débito', icon: Wallet }, { value: 'credito', label: 'Crédito', icon: CreditCard }
]

export const nomeDaForma = (method: FormaDePagamento | null): string => formas.find((m) => m.value === method)?.label ?? ''
