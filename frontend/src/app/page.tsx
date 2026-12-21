import Redirect from '@/app/Redirect'

/** Tela inicial do sistema: o PDV. O sistema não tem login. */
export default function Home() {
  return <Redirect to="/vendas" />
}
