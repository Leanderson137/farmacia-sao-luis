import { useEffect, useState } from 'react'

/** O valor depois que a pessoa para de mexer nele por alguns milissegundos (para não buscar a cada tecla). */
export const useValorAtrasado = <T>(valor: T, espera: number): T => {
  const [atrasado, setAtrasado] = useState(valor)
  useEffect(() => {
    const timer = setTimeout(() => setAtrasado(valor), espera)
    return () => clearTimeout(timer)
  }, [valor, espera])
  return atrasado
}
