import type { NextConfig } from 'next'

/**
 * O frontend é gerado como arquivos estáticos (pasta out/) por "npm run build".
 * O backend Spring Boot serve essa pasta junto com a API, então na farmácia basta ligar o backend.
 * No desenvolvimento, "npm run dev" abre as telas em http://127.0.0.1:5174 chamando a API na porta 5000.
 */
const nextConfig: NextConfig = {
  // O projeto tem um package-lock na raiz e outro aqui; as telas são só esta pasta.
  turbopack: { root: import.meta.dirname },
  output: 'export',
  trailingSlash: true,
  images: { unoptimized: true },
  devIndicators: false,
  reactStrictMode: true
}

export default nextConfig
