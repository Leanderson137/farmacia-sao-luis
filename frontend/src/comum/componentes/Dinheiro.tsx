export const Dinheiro = ({ value, signed = false }: { value: number | null | undefined; signed?: boolean }) => {
  const amount = Number(value ?? 0)
  const text = amount.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
  return <span className={signed ? (amount < 0 ? 'text-danger' : amount > 0 ? 'text-success' : '') : ''}>{text}</span>
}
