import { AccesoDenegado } from './api'

// No pasa por el agent: usa los endpoints REST del mcp-server con el mismo token.
// Con VITE_MCP_BASE_URL (front en otro dominio, p. ej. Netlify) se llama directo al mcp-server;
// sin ella, mismo origen: nginx (o el proxy de Vite) reenvia /datos-api/ al mcp-server.
const BASE = import.meta.env.VITE_MCP_BASE_URL?.trim().replace(/\/+$/, '') || '/datos-api'

export type Registro = Record<string, unknown>

export interface Pagina<T> {
  content: T[]
  page: { size: number; number: number; totalElements: number; totalPages: number }
}

export function enc(valor: string): string {
  return encodeURIComponent(valor)
}

export async function pedir<T = unknown>(
  metodo: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE', ruta: string, token: string, cuerpo?: unknown,
): Promise<T> {
  const result = await fetch(`${BASE}${ruta}`, {
    method: metodo,
    headers: {
      Authorization: `Bearer ${token}`,
      ...(cuerpo === undefined ? {} : { 'Content-Type': 'application/json' }),
    },
    body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo),
  })
  if (result.status === 401) throw new AccesoDenegado('El token de acceso dejó de ser válido.')
  const texto = await result.text()
  let datos: unknown = null
  try { datos = texto ? JSON.parse(texto) : null } catch { datos = null }
  if (!result.ok) {
    // Los errores del servidor llegan con "detail"; los del proxy, como HTML.
    if (datos && typeof datos === 'object' && 'detail' in datos && typeof datos.detail === 'string') {
      throw new Error(datos.detail)
    }
    throw new Error(result.status === 404
      ? 'No se encontró el registro.'
      : 'No se pudo completar la operación. Inténtalo de nuevo en un momento.')
  }
  return datos as T
}
