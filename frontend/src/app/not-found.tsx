import Redirect from '@/app/Redirect'

/** Endereço desconhecido: volta para o PDV. */
export default function NotFound() {
  return <Redirect to="/vendas" />
}
