export const tiposDeMovimentacao: Record<string, string> = {
  entry: 'Entrada manual', purchase: 'Compra (NF)', sale: 'Venda', sale_return: 'Devolução de cliente',
  adjustment: 'Ajuste', inventory: 'Inventário', loss: 'Perda'
}

export const motivosDePerda: Record<string, string> = {
  vencimento: 'Vencimento', avaria: 'Avaria', furto: 'Furto/extravio', recolhimento: 'Recolhimento', outro: 'Outro'
}

export const formasDePagamento: Record<string, string> = {
  dinheiro: 'Dinheiro', pix: 'Pix', debito: 'Débito', credito: 'Crédito', boleto: 'Boleto', outro: 'Outro',
  estorno_cartao: 'Estorno no cartão'
}

export const situacoesDaVenda: Record<string, string> = {
  completed: 'Concluída', cancelled: 'Cancelada', partially_returned: 'Devolução parcial', returned: 'Devolvida'
}

export const tiposDeReceita: Record<string, string> = {
  notificacao_a: 'Notificação A (amarela)',
  notificacao_b1: 'Notificação B1 (azul)',
  notificacao_b2: 'Notificação B2 (azul)',
  controle_especial: 'Receita de controle especial (C1, C5 e outras)',
  notificacao_retinoide: 'Notificação de retinoide (C2)',
  notificacao_talidomida: 'Notificação de talidomida (C3)',
  antimicrobiano: 'Receita de antimicrobiano'
}

export const situacoesFiscais: Record<string, string> = {
  pending: 'Pendente', processing: 'Processando', authorized: 'Autorizada', rejected: 'Rejeitada',
  contingency: 'Contingência', cancelled: 'Cancelada', not_required: 'Não necessária'
}
