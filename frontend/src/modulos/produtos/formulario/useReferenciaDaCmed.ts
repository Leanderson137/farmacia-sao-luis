import { useEffect, useState } from 'react'
import { useValorAtrasado } from '@/comum/hooks/useValorAtrasado'
import { catalogoApi, type CatalogoResponse } from '@/modulos/anvisa'

/**
 * Procura o código de barras na tabela da CMED, para mostrar o Preço Fábrica e oferecer o preenchimento.
 * Um item já conhecido (vindo da tabela) não é buscado de novo.
 */
export const useReferenciaDaCmed = (barcode: string, conhecido: CatalogoResponse | null): CatalogoResponse | null => {
  const doConhecido = conhecido !== null && (!barcode || [conhecido.ean1, conhecido.ean2, conhecido.ean3].includes(barcode))
  const codigo = useValorAtrasado(!doConhecido && /^\d{8}$|^\d{12,14}$/.test(barcode) ? barcode : '', 300)
  const [encontrado, setEncontrado] = useState<{ codigo: string; item: CatalogoResponse | null } | null>(null)
  useEffect(() => {
    if (!codigo) return
    let active = true
    // É só uma ajuda no cadastro: se a consulta falhar, o formulário continua sem a referência.
    catalogoApi.buscarPorEan(codigo).then((item) => { if (active) setEncontrado({ codigo, item }) }).catch(() => undefined)
    return () => { active = false }
  }, [codigo])
  if (doConhecido) return conhecido
  return encontrado?.codigo === barcode ? encontrado.item : null
}
