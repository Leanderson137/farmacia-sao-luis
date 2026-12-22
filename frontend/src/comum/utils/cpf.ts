export const normalizarCpf = (value: string): string => value.replace(/\D/g, '')

export const formatarCpf = (value: string): string => {
  const digits = normalizarCpf(value).slice(0, 11)
  return digits
    .replace(/^(\d{3})(\d)/, '$1.$2')
    .replace(/^(\d{3})\.(\d{3})(\d)/, '$1.$2.$3')
    .replace(/(\d{3})(\d{1,2})$/, '$1-$2')
}

export const cpfValido = (value: string): boolean => {
  const cpf = normalizarCpf(value)
  if (!/^\d{11}$/.test(cpf) || /^(\d)\1{10}$/.test(cpf)) return false

  const digit = (length: number): number => {
    let sum = 0
    for (let index = 0; index < length; index += 1) {
      sum += Number(cpf[index]) * (length + 1 - index)
    }
    const result = (sum * 10) % 11
    return result === 10 ? 0 : result
  }

  return digit(9) === Number(cpf[9]) && digit(10) === Number(cpf[10])
}
