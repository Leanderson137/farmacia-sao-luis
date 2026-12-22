'use client'

import { useEffect } from 'react'

/** Leva para outra tela trocando o endereço inteiro. */
export function Redirecionar({ to }: { to: string }) {
  useEffect(() => { window.location.replace(to) }, [to])
  return null
}
