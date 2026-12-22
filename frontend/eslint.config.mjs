import nextVitals from 'eslint-config-next/core-web-vitals'
import nextTs from 'eslint-config-next/typescript'

/**
 * As fronteiras do frontend, conferidas pelo lint como o ModulosTest confere as do backend:
 * comum não conhece os módulos, e um módulo só usa de outro o que o index.ts dele exporta.
 */
const PORTA_DE_ENTRADA = {
  group: ['@/modulos/*/*'],
  message: 'Use só o que o módulo exporta no index.ts: import { ... } from "@/modulos/<modulo>".'
}
const saidaDoModulo = (caminho) => ({
  group: [caminho],
  message: 'Este caminho sai do módulo. Entre módulos use "@/modulos/<modulo>"; para o que é de todos, "@/comum/...".'
})

const config = [
  ...nextVitals,
  ...nextTs,
  { ignores: ['.next/**', 'out/**', 'next-env.d.ts', 'src/comum/api/esquema.ts'] },
  {
    rules: {
      '@typescript-eslint/no-explicit-any': 'error',
      '@typescript-eslint/consistent-type-imports': ['error', { fixStyle: 'inline-type-imports' }],
      'import/no-cycle': 'error',
      'no-restricted-imports': ['error', { patterns: [PORTA_DE_ENTRADA] }],
      // As telas são arquivos estáticos servidos pelo próprio backend: o otimizador de imagens do Next não se aplica.
      '@next/next/no-img-element': 'off',
      // Aspas em texto corrido são normais em português e o React mostra igual.
      'react/no-unescaped-entities': 'off'
    }
  },
  { files: ['src/modulos/*/*.{ts,tsx}'], rules: { 'no-restricted-imports': ['error', { patterns: [PORTA_DE_ENTRADA, saidaDoModulo('../*')] }] } },
  { files: ['src/modulos/*/*/*.{ts,tsx}'], rules: { 'no-restricted-imports': ['error', { patterns: [PORTA_DE_ENTRADA, saidaDoModulo('../../*')] }] } },
  { files: ['src/modulos/*/*/*/*.{ts,tsx}'], rules: { 'no-restricted-imports': ['error', { patterns: [PORTA_DE_ENTRADA, saidaDoModulo('../../../*')] }] } },
  {
    // As etapas recebem a venda inteira num objeto, com as refs dos campos dentro. A regra não distingue passar uma ref de ler
    // o valor dela durante o desenho da tela, e acusa todas as etapas; aqui elas só são lidas em eventos e efeitos.
    files: ['src/modulos/vendas/venda/**'],
    rules: { 'react-hooks/refs': 'off' }
  },
  {
    files: ['src/comum/**'],
    rules: {
      'no-restricted-imports': ['error', {
        patterns: [{ group: ['@/modulos/**', '@/app/**'], message: 'O que está em comum não depende de nenhum módulo.' }]
      }]
    }
  }
]

export default config
