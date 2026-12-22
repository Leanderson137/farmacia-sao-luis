import type { KeyboardEvent as EventoDoReact } from 'react'

const podeReceberFoco = (el: HTMLElement): boolean => !(el as HTMLButtonElement).disabled && !el.hidden && el.offsetParent !== null

/** ↑ ↓ ← → andam pelas opções e campos da etapa, na ordem da tela. Em campos de texto, ← → só saem do campo nas pontas. */
export const moverFoco = (event: KeyboardEvent, body: HTMLElement | null, foraDaEtapa: Array<HTMLElement | null>): boolean => {
  const target = event.target as HTMLElement
  if (!body || event.altKey || event.ctrlKey || event.metaKey) return false
  const forward = event.key === 'ArrowDown' || event.key === 'ArrowRight'
  const vertical = event.key === 'ArrowDown' || event.key === 'ArrowUp'
  const items = Array.from(body.querySelectorAll<HTMLElement>('button, input, select, [tabindex="0"]')).filter((el) => el.tabIndex >= 0 && podeReceberFoco(el))
  if (!items.length) return false
  if (!body.contains(target)) {
    if (foraDaEtapa.includes(target)) return false
    event.preventDefault(); items[0].focus(); return true
  }
  if (target.tagName === 'TEXTAREA') return false
  if (target.tagName === 'SELECT' && vertical) return false
  if (target.tagName === 'INPUT') {
    const input = target as HTMLInputElement
    if (input.type === 'date' || input.type === 'number') return false
    if (!vertical) {
      const atStart = input.selectionStart === 0 && input.selectionEnd === 0
      const atEnd = input.selectionStart === input.value.length
      if ((forward && !atEnd) || (!forward && !atStart)) return false
    }
  }
  const nextItem = items[items.indexOf(target) + (forward ? 1 : -1)]
  if (!nextItem) return false
  event.preventDefault()
  nextItem.focus()
  if (nextItem instanceof HTMLInputElement) nextItem.select()
  return true
}

/** Em formulários, Enter vai para o próximo campo; no último, chama "aoTerminar" (a etapa segue). */
export const enterVaiParaOProximoCampo = (event: EventoDoReact<HTMLElement>, aoTerminar: () => void): void => {
  const target = event.target as HTMLElement
  if (event.key !== 'Enter' || !['INPUT', 'SELECT'].includes(target.tagName)) return
  event.preventDefault()
  const fields = Array.from(event.currentTarget.querySelectorAll<HTMLElement>('input, select'))
    .filter((el) => podeReceberFoco(el) && (el as HTMLInputElement).type !== 'checkbox')
  const following = fields[fields.indexOf(target) + 1]
  if (following) following.focus()
  else aoTerminar()
}
