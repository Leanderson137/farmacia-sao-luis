import { useCallback, useEffect, useEffectEvent, useRef, useState, type DependencyList } from 'react'
import { mensagemDoErro } from '@/comum/utils/erros'

/**
 * Carrega dados da API, com estado de carregamento, erro e recarga. Carrega de novo quando algo de "deps" muda.
 * Se duas buscas ficarem no ar (o filtro mudou no meio), só a resposta da mais nova aparece.
 */
export const useConsulta = <T>(buscar: () => Promise<T>, deps: DependencyList = []) => {
  const [data, setData] = useState<T | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const ultima = useRef(0)
  const buscarAgora = useRef(buscar)
  useEffect(() => { buscarAgora.current = buscar })

  const reload = useCallback(async () => {
    const numero = ultima.current += 1
    setLoading(true)
    setError('')
    try {
      const resposta = await buscarAgora.current()
      if (numero === ultima.current) setData(resposta)
    } catch (erro) {
      if (numero === ultima.current) setError(mensagemDoErro(erro, 'Não foi possível carregar os dados.'))
    } finally {
      if (numero === ultima.current) setLoading(false)
    }
  }, [])

  const carregar = useEffectEvent(() => { void reload() })
  // Buscar na API é sincronizar com algo de fora do React; as dependências são as de quem usa o hook.
  // eslint-disable-next-line react-hooks/exhaustive-deps, react-hooks/set-state-in-effect
  useEffect(() => { carregar() }, deps)

  return { data, loading, error, reload }
}
