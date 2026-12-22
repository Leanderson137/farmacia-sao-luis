/** Uma coluna do arquivo: o campo da linha e o título. */
interface Coluna<L> { key: keyof L & string; label: string }

const escaparCelula = (valor: unknown): string => {
  const texto = valor === null || valor === undefined ? '' : typeof valor === 'number' ? String(valor).replace('.', ',') : String(valor)
  return /[;"\n]/.test(texto) ? `"${texto.replace(/"/g, '""')}"` : texto
}

/** O texto do CSV (separador ;), com o sinal que faz o Excel ler os acentos. */
export const montarCsv = <L extends object>(colunas: Array<Coluna<L>>, linhas: L[]): string => {
  const conteudo = [colunas.map((coluna) => escaparCelula(coluna.label)).join(';')]
  for (const linha of linhas) conteudo.push(colunas.map((coluna) => escaparCelula(linha[coluna.key])).join(';'))
  return `\uFEFF${conteudo.join('\n')}`
}

/** Gera e baixa um CSV a partir de linhas e colunas. */
export const baixarCsv = <L extends object>(nome: string, colunas: Array<Coluna<L>>, linhas: L[]): void => {
  const url = URL.createObjectURL(new Blob([montarCsv(colunas, linhas)], { type: 'text/csv;charset=utf-8' }))
  const link = document.createElement('a')
  link.href = url
  link.download = nome
  link.click()
  URL.revokeObjectURL(url)
}
