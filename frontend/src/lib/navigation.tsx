'use client'

import NextLink from 'next/link'
import { usePathname, useRouter, useSearchParams as useNextSearchParams } from 'next/navigation'
import type { ReactNode } from 'react'

/**
 * Pequena camada de navegação sobre o roteador do Next.js, com a mesma forma de uso
 * que as telas já tinham (Link com "to", NavLink com classe ativa, parâmetros da URL).
 */

interface LinkProps {
  to: string
  className?: string
  children: ReactNode
}

export const Link = ({ to, className, children }: LinkProps) => (
  <NextLink href={to} className={className}>{children}</NextLink>
)

interface NavLinkProps {
  to: string
  className: (state: { isActive: boolean }) => string
  title?: string
  'aria-label'?: string
  children: ReactNode
}

/** Link do menu: fica "ativo" quando a tela aberta é a dele. */
export const NavLink = ({ to, className, children, ...rest }: NavLinkProps) => {
  const pathname = usePathname() ?? ''
  const isActive = pathname === to || pathname.startsWith(`${to}/`)
  return (
    <NextLink href={to} className={className({ isActive })} aria-current={isActive ? 'page' : undefined} {...rest}>
      {children}
    </NextLink>
  )
}

type ParamsInit = Record<string, string> | URLSearchParams

/** Lê e altera os parâmetros da URL (por exemplo ?aba=validade). */
export const useSearchParams = (): [URLSearchParams, (next: ParamsInit, options?: { replace?: boolean }) => void] => {
  const params = useNextSearchParams()
  const router = useRouter()
  const pathname = usePathname() ?? ''
  const current = new URLSearchParams(params?.toString() ?? '')
  const setParams = (next: ParamsInit, options: { replace?: boolean } = {}) => {
    const query = new URLSearchParams(next as Record<string, string>).toString()
    const url = query ? `${pathname}?${query}` : pathname
    if (options.replace) router.replace(url, { scroll: false })
    else router.push(url, { scroll: false })
  }
  return [current, setParams]
}
