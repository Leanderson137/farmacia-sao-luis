import { useCallback, useEffect, useRef, useState } from 'react'
import { mensagemDoErro } from '@/comum/utils/erros'
import { produtosApi, type ProdutoResponse } from '@/modulos/produtos'
import { lerBusca } from './calculos'

/** Com milhares de produtos cadastrados, a busca é feita no servidor (nome, princípio ativo ou código). */
const buscarNoServidor = (term: string): Promise<ProdutoResponse[]> =>
  produtosApi.listar({ search: term, limit: 40, sort: 'stock' })

/**
 * O campo de busca do PDV: o que foi digitado, os produtos encontrados e o que está destacado pelas setas.
 * Se a busca falhar, "avisar" recebe o motivo: lista vazia tem de querer dizer que o produto não existe mesmo.
 */
export const useBuscaDeProdutos = (avisar: (mensagem: string) => void) => {
  const [search, setSearch] = useState('')
  const [results, setResults] = useState<ProdutoResponse[]>([])
  const [resultsTerm, setResultsTerm] = useState('')
  const [highlight, setHighlight] = useState(-1)
  const inputRef = useRef<HTMLInputElement>(null)
  const listRef = useRef<HTMLUListElement>(null)
  const { quantity, term } = lerBusca(search)

  const mostrar = useCallback((rows: ProdutoResponse[], buscado: string) => {
    setResults(rows); setResultsTerm(buscado); setHighlight(buscado ? 0 : -1)
  }, [])

  useEffect(() => {
    let active = true
    const timer = setTimeout(() => {
      buscarNoServidor(term).then((rows) => { if (active) mostrar(rows, term) })
        .catch((erro: unknown) => { if (active) avisar(mensagemDoErro(erro)) })
    }, term ? 180 : 0)
    return () => { active = false; clearTimeout(timer) }
  }, [term, mostrar, avisar])

  // Mantém o produto destacado visível enquanto anda com as setas.
  useEffect(() => {
    if (highlight >= 0) listRef.current?.querySelectorAll('li')[highlight]?.scrollIntoView({ block: 'nearest' })
  }, [highlight])

  const move = (delta: number) => setHighlight((current) => Math.min(results.length - 1, Math.max(term ? 0 : -1, current + delta)))

  /** O produto que Enter escolhe (quem chama trata a falha). O leitor de código de barras digita e aperta Enter antes da busca terminar: procura o código direto. */
  const escolher = async (): Promise<{ product?: ProdutoResponse; codigoDesconhecido?: boolean }> => {
    const exact = results.find((p) => p.barcode === term || p.sku === term) ??
      (/^[\w-]{4,}$/.test(term) ? (await produtosApi.buscarPorCodigo(term)).product : null)
    if (exact) return { product: exact }
    if (/^\d{8,14}$/.test(term)) return { codigoDesconhecido: true }
    // A lista pode estar atrasada em relação ao que foi digitado: busca de novo antes de escolher.
    if (resultsTerm === term) return { product: results[Math.max(0, highlight)] }
    return { product: (await buscarNoServidor(term))[0] }
  }

  /** Atualiza a lista (o estoque muda depois de cada venda). */
  const recarregar = () => { void buscarNoServidor(term).then((rows) => mostrar(rows, term)).catch((erro: unknown) => avisar(mensagemDoErro(erro))) }

  return {
    search, setSearch, term, quantity, results, highlight, highlighted: results[highlight] as ProdutoResponse | undefined,
    inputRef, listRef, move, escolher, recarregar, focus: () => inputRef.current?.focus()
  }
}
