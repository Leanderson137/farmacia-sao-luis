import type { ReactNode } from 'react'

/** A venda anda uma pergunta por vez: itens → cliente → receita (se precisar) → desconto → pagamento. */
export type Etapa = 'itens' | 'cliente' | 'receita' | 'desconto' | 'pagamento'

/** Dentro da etapa do cliente: digitar o CPF, perguntar se cadastra, cadastrar. */
export type ModoDoCliente = 'cpf' | 'askRegister' | 'register'

export const nomesDasEtapas: Record<Etapa, string> = { itens: 'Itens', cliente: 'Cliente', receita: 'Receita', desconto: 'Desconto', pagamento: 'Pagamento' }

/** As teclas que valem em cada etapa, mostradas no rodapé. */
export const teclasDasEtapas: Record<Etapa, ReactNode> = {
  itens: <><kbd>↑</kbd><kbd>↓</kbd> escolher na lista <kbd>Enter</kbd> lançar <kbd>3*</kbd> quantidade <kbd>+</kbd><kbd>−</kbd> ajustar <kbd>Del</kbd> tirar <kbd>F3</kbd> editar cupom</>,
  cliente: <><kbd>↑</kbd><kbd>↓</kbd> escolher <kbd>Enter</kbd> confirmar <kbd>Esc</kbd> voltar <kbd>F4</kbd> buscar produto</>,
  receita: <><kbd>Enter</kbd> próximo campo <kbd>↑</kbd><kbd>↓</kbd> escolher <kbd>Esc</kbd> voltar</>,
  desconto: <><kbd>←</kbd><kbd>→</kbd> escolher <kbd>Enter</kbd> confirmar <kbd>Esc</kbd> voltar</>,
  pagamento: <><kbd>↑</kbd><kbd>↓</kbd> forma de pagamento <kbd>Enter</kbd> confirmar <kbd>Esc</kbd> voltar</>
}
