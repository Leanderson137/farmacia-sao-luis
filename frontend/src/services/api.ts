// No desenvolvimento (npm run dev) as telas ficam na porta 5174 e a API na 5000.
// Depois do build o Spring Boot serve as telas e a API no mesmo endereço, então basta "/api".
// Para outro endereço, defina NEXT_PUBLIC_API_URL.
const API_BASE_URL = process.env.NEXT_PUBLIC_API_URL
  || (process.env.NODE_ENV === 'development' ? 'http://localhost:5000/api' : '/api')

interface ApiErrorResponse {
  message?: string
  error?: string
}

/** Cliente HTTP da API. O sistema não tem login, então nenhuma credencial é enviada. */
const request = async <T>(endpoint: string, options: RequestInit = {}): Promise<T> => {
  let response: Response
  try {
    response = await fetch(`${API_BASE_URL}${endpoint}`, {
      ...options,
      headers: { 'Content-Type': 'application/json', ...options.headers }
    })
  } catch {
    throw new Error('Não foi possível falar com o servidor. Verifique se ele está ligado (npm run dev).')
  }

  if (!response.ok) {
    const errorData = await response.json().catch(() => null) as ApiErrorResponse | null
    throw new Error(errorData?.message || errorData?.error || 'Erro ao se comunicar com o servidor.')
  }

  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}

const withBody = (method: string, body: unknown): RequestInit => ({ method, body: JSON.stringify(body) })

export default {
  get: <T>(endpoint: string) => request<T>(endpoint),
  post: <T, Body>(endpoint: string, body: Body) => request<T>(endpoint, withBody('POST', body)),
  put: <T, Body>(endpoint: string, body: Body) => request<T>(endpoint, withBody('PUT', body)),
  patch: <T, Body>(endpoint: string, body: Body) => request<T>(endpoint, withBody('PATCH', body)),
  delete: <T>(endpoint: string) => request<T>(endpoint, { method: 'DELETE' }),
  /** Envia um arquivo inteiro no corpo da requisição. */
  upload: <T>(endpoint: string, file: Blob) =>
    request<T>(endpoint, { method: 'POST', body: file, headers: { 'Content-Type': 'application/octet-stream' } })
}
