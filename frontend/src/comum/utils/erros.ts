/** Erro com a mensagem pronta para a pessoa ler na tela. */
export class Aviso extends Error {
  constructor(mensagem: string) {
    super(mensagem)
    this.name = 'Aviso'
  }
}

/**
 * O que mostrar quando algo falha: a mensagem do Aviso ou, se for um defeito inesperado do programa (cuja mensagem é
 * técnica e em inglês), um texto geral. O detalhe do defeito fica no console.
 */
export const mensagemDoErro = (erro: unknown, padrao = 'Não foi possível concluir a operação.'): string => {
  if (erro instanceof Aviso) return erro.message
  console.error(erro)
  return padrao
}
