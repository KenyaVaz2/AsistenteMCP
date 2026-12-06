import { useState } from 'react'
import type { FormEvent } from 'react'
import { comprobarAcceso } from '../lib/api'

export function AccesoChat({ onAcceso }: { onAcceso: (token: string) => void }) {
  const [pending, setPending] = useState(false)
  const [error, setError] = useState('')

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    const token = String(new FormData(event.currentTarget).get('token') ?? '').trim()
    if (!token || pending) return

    setError('')
    setPending(true)
    try {
      await comprobarAcceso(token)
      onAcceso(token)
    } catch (failure) {
      setError(failure instanceof Error && !(failure instanceof TypeError)
        ? failure.message
        : 'No se pudo conectar con el agente. Inténtalo de nuevo.')
    } finally {
      setPending(false)
    }
  }

  return (
    <main className="access-screen">
      <form className="glass access-form" onSubmit={submit}>
        <h1>Acceder al asistente académico</h1>
        <label htmlFor="token">Token de acceso</label>
        <input id="token" name="token" type="password" autoComplete="off" required disabled={pending} />
        <button type="submit" disabled={pending}>{pending ? 'Comprobando acceso…' : 'Acceder'}</button>
        {error && <p role="alert">{error}</p>}
      </form>
    </main>
  )
}
