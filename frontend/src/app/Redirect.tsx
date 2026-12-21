'use client'

import { useEffect } from 'react'

/** Endereços antigos continuam funcionando: levam para a tela nova (com o endereço exato, como antes). */
export default function Redirect({ to }: { to: string }) {
  useEffect(() => { window.location.replace(to) }, [to])
  return null
}
