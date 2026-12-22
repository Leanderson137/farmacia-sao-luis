import { Redirecionar } from '@/comum/navegacao/Redirecionar'

/** Endereço desconhecido: volta para o PDV. */
export default function NotFound() {
  return <Redirecionar to="/vendas" />
}
