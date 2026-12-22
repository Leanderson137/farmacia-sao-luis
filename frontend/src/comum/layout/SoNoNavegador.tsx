'use client'

import { useSyncExternalStore, type ReactNode } from 'react'

const semMudancas = () => () => undefined

/**
 * As telas usam dados do navegador (armazenamento local, tamanho da janela), então só aparecem depois que a
 * página abre no navegador. Elas são importadas direto (sem carregamento preguiçoso): assim o primeiro clique
 * em cada item do menu abre na hora, sem a espera que o React impõe ao revelar um componente carregado depois.
 */
export function SoNoNavegador({ children }: { children: ReactNode }) {
  const noNavegador = useSyncExternalStore(semMudancas, () => true, () => false)
  return noNavegador ? children : null
}
