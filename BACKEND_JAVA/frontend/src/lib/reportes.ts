import { AccesoDenegado } from './api'

// Con VITE_MCP_BASE_URL (front en otro dominio, p. ej. Netlify) se llama directo al mcp-server;
// sin ella, mismo origen: nginx (o el proxy de Vite) reenvia estas rutas al mcp-server.
const BASE = import.meta.env.VITE_MCP_BASE_URL?.trim().replace(/\/+$/, '') || '/reportes-api'

export interface EnvioCorreo {
  boleta: string
  destinatario: string
  mensaje: string
}

async function pedir(boleta: string, accion: 'reporte' | 'enviarExpediente', token: string): Promise<Response> {
  const result = await fetch(`${BASE}/estudiantes/${encodeURIComponent(boleta)}/${accion}`, {
    method: accion === 'reporte' ? 'GET' : 'POST',
    headers: { Authorization: `Bearer ${token}` },
  })
  if (result.status === 401) throw new AccesoDenegado('El token de acceso dejó de ser válido.')
  if (!result.ok) {
    // Los errores del servidor llegan con "detail"; los del proxy, como HTML.
    const problema: unknown = await result.json().catch(() => null)
    if (problema && typeof problema === 'object' && 'detail' in problema && typeof problema.detail === 'string') {
      throw new Error(problema.detail)
    }
    throw new Error(accion === 'reporte'
      ? 'No se pudo generar el expediente. Inténtalo de nuevo en un momento.'
      : 'No se pudo confirmar el envío. Revisa la bandeja de destino antes de reintentar.')
  }
  return result
}

export async function descargarExpediente(boleta: string, token: string): Promise<string> {
  const archivo = await (await pedir(boleta, 'reporte', token)).blob()
  const nombre = `expediente_${boleta}.pdf`
  const url = URL.createObjectURL(archivo)
  const enlace = document.createElement('a')
  enlace.href = url
  enlace.download = nombre
  enlace.click()
  window.setTimeout(() => URL.revokeObjectURL(url), 1000)
  return nombre
}

export async function enviarExpediente(boleta: string, token: string): Promise<EnvioCorreo> {
  return await (await pedir(boleta, 'enviarExpediente', token)).json() as EnvioCorreo
}
