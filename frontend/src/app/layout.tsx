import type { Metadata, Viewport } from 'next'
import type { ReactNode } from 'react'
import 'bootstrap/dist/css/bootstrap.min.css'
import '@fontsource-variable/archivo/wdth.css'
import '@/comum/estilos/base.css'
import '@/comum/componentes/componentes.css'

export const metadata: Metadata = {
  title: 'Farmácia São Luís',
  // A mesma arte do atalho da área de trabalho: o Edge mostra este ícone na barra de tarefas.
  // Ao trocar a imagem, aumente o número: o navegador guarda o ícone pelo endereço.
  // O .ico tem desenhos próprios para os tamanhos pequenos, onde a foto viraria um borrão.
  icons: {
    icon: [
      { url: '/icone-fsl.ico?v=3', sizes: '16x16 20x20 24x24 32x32 40x40 48x48', type: 'image/x-icon' },
      { url: '/favicon.png?v=3', sizes: '256x256', type: 'image/png' }
    ]
  }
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
