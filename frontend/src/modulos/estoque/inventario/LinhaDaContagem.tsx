import { memo } from 'react'
import { formatarData } from '@/comum/utils/formato'
import type { InventarioItemResponse } from '../tipos'

/** Um lote da folha. Só redesenha quando a contagem dele muda (a folha pode ter centenas de linhas). */
export const LinhaDaContagem = memo(({ item, value, editable, onChange }: {
  item: InventarioItemResponse; value: string; editable: boolean; onChange: (itemId: string, value: string) => void
}) => {
  const diff = value === '' ? null : Number(value) - item.systemQuantity
  return (
    <tr>
      <td>{item.productName}</td><td>{item.lotNumber}</td><td>{formatarData(item.expirationDate)}</td>
      <td className="num">{item.systemQuantity}</td>
      <td>{editable ? <input type="number" min={0} className="form-control form-control-sm" value={value} onChange={(e) => onChange(item.id, e.target.value)} /> : (item.countedQuantity ?? '—')}</td>
      <td className={`num ${diff ? (diff < 0 ? 'text-danger' : 'text-success') : ''}`}>{diff === null ? '—' : `${diff > 0 ? '+' : ''}${diff}`}</td>
    </tr>
  )
})
LinhaDaContagem.displayName = 'LinhaDaContagem'
