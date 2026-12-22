import path from 'node:path'
import { defineConfig } from 'vitest/config'

/** Testes das telas e funções do frontend (npm test em frontend/, ou na raiz junto com os do backend). */
export default defineConfig({
  resolve: { alias: { '@': path.resolve(import.meta.dirname, 'src') } },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/comum/testes/preparar.ts'],
    include: ['src/**/*.test.{ts,tsx}'],
    css: false
  }
})
