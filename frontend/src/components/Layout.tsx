import { ReactNode, useEffect, useState } from 'react'
import { useRouter } from 'next/navigation'
import { NavLink } from '@/lib/navigation'
import type { LucideIcon } from 'lucide-react'
import {
  ShoppingCart, Receipt, Package, Truck, Landmark, BarChart3, ShieldCheck, Settings, PanelLeftClose, PanelLeftOpen
} from 'lucide-react'
import BrandLogo from '@/components/BrandLogo'
import '@/components/Layout.css'

interface NavItem {
  path: string
  label: string
  icon: LucideIcon
}

// Grupos separados só por espaço: vender, abastecer, acompanhar.
const navGroups: NavItem[][] = [
  [
    { path: '/vendas', label: 'Vendas', icon: ShoppingCart },
    { path: '/historico-vendas', label: 'Histórico', icon: Receipt }
  ],
  [
    { path: '/estoque', label: 'Estoque', icon: Package },
    { path: '/compras', label: 'Compras', icon: Truck }
  ],
  [
    { path: '/financeiro', label: 'Financeiro', icon: Landmark },
    { path: '/relatorios', label: 'Relatórios', icon: BarChart3 },
    { path: '/controlados', label: 'Controlados', icon: ShieldCheck }
  ]
]

// A navegação pode ser recolhida só com os ícones; a escolha fica guardada neste computador.
const STORAGE_KEY = 'fsl.navRecolhida'
const readCollapsed = (): boolean => {
  try { return localStorage.getItem(STORAGE_KEY) === '1' } catch { return false }
}

const Layout = ({ children }: { children: ReactNode }) => {
  const [collapsed, setCollapsed] = useState(readCollapsed)
  const toggle = () => {
    const next = !collapsed
    setCollapsed(next)
    try { localStorage.setItem(STORAGE_KEY, next ? '1' : '0') } catch { /* sem armazenamento: vale só nesta tela */ }
  }
  const linkClass = ({ isActive }: { isActive: boolean }) => `rail-link${isActive ? ' active' : ''}`

  // Deixa todas as telas prontas em segundo plano: o primeiro clique em cada uma já abre na hora.
  const router = useRouter()
  useEffect(() => {
    for (const group of navGroups) for (const item of group) router.prefetch(item.path)
    router.prefetch('/configuracoes')
  }, [router])

  return (
    <div className={`app-shell${collapsed ? ' rail-collapsed' : ''}`}>
      <aside className="app-rail">
        <div className="rail-brand">
          <BrandLogo />
          <span className="rail-brand-name"><small>Farmácia</small>São Luís</span>
          <button type="button" className="rail-toggle" onClick={toggle}
            aria-label={collapsed ? 'Abrir o menu' : 'Recolher o menu'} title={collapsed ? 'Abrir o menu' : 'Recolher o menu'} aria-expanded={!collapsed}>
            {collapsed ? <PanelLeftOpen size={18} strokeWidth={1.75} /> : <PanelLeftClose size={18} strokeWidth={1.75} />}
          </button>
        </div>

        <nav className="rail-nav" aria-label="Menu principal">
          {navGroups.map((group, index) => (
            <div key={index} className="rail-group">
              {group.map(({ path, label, icon: Icon }) => (
                <NavLink key={path} to={path} className={linkClass} title={collapsed ? label : undefined} aria-label={label}>
                  <Icon size={18} strokeWidth={1.75} />
                  <span className="rail-label">{label}</span>
                </NavLink>
              ))}
            </div>
          ))}
        </nav>

        <div className="rail-footer">
          <NavLink to="/configuracoes" className={linkClass} title={collapsed ? 'Configurações' : undefined} aria-label="Configurações">
            <Settings size={18} strokeWidth={1.75} />
            <span className="rail-label">Configurações</span>
          </NavLink>
        </div>
      </aside>

      <main className="app-main">{children}</main>
    </div>
  )
}

export default Layout
