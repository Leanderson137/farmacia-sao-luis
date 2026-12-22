/**
 * Contas de dinheiro em centavos inteiros, com a mesma regra do backend (Dinheiro.java): meio centavo sobe.
 * Assim o total que a tela mostra é o mesmo que o servidor grava.
 */
export const emCentavos = (reais: number): number => Math.round(reais * 100)

/** Uma porcentagem (com até 4 casas) de um valor em centavos. */
export const percentual = (centavos: number, porcentagem: number): number =>
  Math.round(centavos * Math.round(porcentagem * 10_000) / 1_000_000)
