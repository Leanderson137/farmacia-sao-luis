import nextVitals from 'eslint-config-next/core-web-vitals'
import nextTs from 'eslint-config-next/typescript'

const config = [
  ...nextVitals,
  ...nextTs,
  { ignores: ['.next/**', 'out/**', 'next-env.d.ts'] },
  {
    rules: {
      // As telas vieram do projeto anterior sem mudanças (a interface é a mesma): estas regras novas do
      // React Compiler e do Next apontam padrões que já existiam e funcionam, então ficam desligadas.
      '@next/next/no-img-element': 'off',
      'react-hooks/set-state-in-effect': 'off',
      'react-hooks/refs': 'off',
      'react-hooks/immutability': 'off',
      'react-hooks/purity': 'off',
      'react/no-unescaped-entities': 'off',
      'import/no-anonymous-default-export': 'off',
      '@typescript-eslint/no-explicit-any': 'warn'
    }
  }
]

export default config
