'use client'

import { useEffect, useState, type ReactNode } from 'react'

/**
 * As telas usam dados do navegador (armazenamento local, tamanho da janela), então só aparecem depois que a
 * página abre no navegador. Elas são importadas direto (sem carregamento preguiçoso): assim o primeiro clique
 * em cada item do menu abre na hora, sem a espera que o React impõe ao revelar um componente carregado depois.
 */
export default function SoNoNavegador({ children }: { children: ReactNode }) {
  const [noNavegador, setNoNavegador] = useState(false)
  useEffect(() => setNoNavegador(true), [])
  return noNavegador ? children : null
}
