export const areasDaAuditoria: Record<string, string> = {
  product: 'Produto', lot: 'Lote', sale: 'Venda', supplier: 'Fornecedor', purchase_order: 'Pedido de compra', goods_receipt: 'Nota de entrada',
  inventory_count: 'Inventário', payable: 'Conta a pagar', receivable: 'Conta a receber', financial_transaction: 'Lançamento',
  financial_account: 'Conta financeira', chart_account: 'Plano de contas', recurring_expense: 'Gasto fixo', company_settings: 'Empresa',
  payment_settings: 'Taxas', reference_table: 'Tabela ANVISA', backup: 'Backup', backup_settings: 'Configuração do backup', database: 'Banco de dados'
}

export const acoesDaAuditoria: Record<string, string> = {
  create: 'Criou', update: 'Alterou', delete: 'Excluiu', bulk_create: 'Cadastrou em lote', price_change: 'Alterou preço', discard: 'Descartou',
  movement_loss: 'Perda', movement_adjustment: 'Ajuste', sale_discount: 'Desconto na venda', sale_cancel: 'Cancelou venda',
  sale_return: 'Devolução de venda', cancel: 'Cancelou/estornou', close: 'Encerrou', count: 'Registrou contagem', pay: 'Pagou',
  receive: 'Recebeu', adjust: 'Ajustou', transfer: 'Transferiu', order_sent: 'Enviou pedido', order_cancelled: 'Cancelou pedido',
  import: 'Importou', upload: 'Enviou arquivo', restore: 'Restaurou', data_reset: 'Zerou os dados', test_stock: 'Lançou estoque de teste',
  test_stock_removed: 'Removeu estoque de teste'
}

export const resumirAlteracao = (value: unknown): string => {
  if (!value || typeof value !== 'object') return ''
  return Object.entries(value as Record<string, unknown>).slice(0, 6).map(([key, item]) => {
    if (item && typeof item === 'object' && 'from' in (item as object)) {
      const change = item as { from: unknown; to: unknown }
      return `${key}: ${String(change.from ?? '—')} → ${String(change.to ?? '—')}`
    }
    return `${key}: ${typeof item === 'object' ? JSON.stringify(item) : String(item)}`
  }).join(' · ')
}
