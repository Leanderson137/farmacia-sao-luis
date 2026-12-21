import type { Metadata, Viewport } from 'next'
import type { ReactNode } from 'react'
import 'bootstrap/dist/css/bootstrap.min.css'
import '@fontsource-variable/archivo/wdth.css'
import '@/styles/index.css'

export const metadata: Metadata = {
  title: 'Farmácia São Luís',
  icons: { icon: { url: '/favicon.png', type: 'image/png' } }
}

export const viewport: Viewport = { width: 'device-width', initialScale: 1 }

/** Estrutura comum a todas as telas. O conteúdo de cada tela roda só no navegador (sistema local, sem login). */
export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="pt-BR">
      <body>
        <div id="root">{children}</div>
      </body>
    </html>
  )
}
