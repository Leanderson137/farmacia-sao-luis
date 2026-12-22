'use client'

import Link from 'next/link'
import { useEffect } from 'react'

/** Falha inesperada numa tela: em vez de tudo em branco, um aviso e o caminho para continuar. O detalhe fica no console. */
export default function ErroNaTela({ error, reset }: { error: Error; reset: () => void }) {
  useEffect(() => { console.error(error) }, [error])
  return (
    <main className="container py-5" style={{ maxWidth: 640 }}>
      <h1>Esta tela parou de funcionar</h1>
      <p>O que já foi registrado está salvo. Tente abrir a tela de novo; se continuar, recarregue o sistema.</p>
      <div className="d-flex gap-2">
        <button type="button" className="btn btn-primary" onClick={reset}>Tentar de novo</button>
        <Link href="/vendas" className="btn btn-outline-secondary">Ir para Vendas</Link>
      </div>
    </main>
  )
}
