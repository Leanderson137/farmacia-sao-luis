import { Redirecionar } from '@/comum/navegacao/Redirecionar'

/** Tela inicial do sistema: o PDV. O sistema não tem login. */
export default function Home() {
  return <Redirecionar to="/vendas" />
}
