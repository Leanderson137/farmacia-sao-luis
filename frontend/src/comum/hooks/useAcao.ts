import { useCallback, useRef, useState } from 'react'
import { mensagemDoErro } from '@/comum/utils/erros'

/**
 * Executa uma ação (salvar, excluir...) guardando o estado de envio e a mensagem de erro.
 * Uma de cada vez: clique duplo ou tecla repetida enquanto a primeira está no ar não envia de novo.
 */
export const useAcao = () => {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const emAndamento = useRef(false)
  const run = useCallback(async <T>(action: () => Promise<T>): Promise<T | undefined> => {
    if (emAndamento.current) return undefined
    emAndamento.current = true
    setBusy(true)
    setError('')
    try {
      return await action()
    } catch (erro) {
      setError(mensagemDoErro(erro))
      return undefined
    } finally {
      emAndamento.current = false
      setBusy(false)
    }
  }, [])
  return { busy, error, setError, run }
}
