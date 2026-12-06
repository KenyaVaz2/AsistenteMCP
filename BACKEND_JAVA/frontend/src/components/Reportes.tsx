import { useState } from 'react'
import type { FormEvent } from 'react'
import { Download, FileText, Mail } from 'lucide-react'
import { AccesoDenegado } from '../lib/api'
import { descargarExpediente, enviarExpediente } from '../lib/reportes'

type Aviso = { tipo: 'ok' | 'error'; texto: string }

export function Reportes({ token, oculto, onSinAcceso }: { token: string; oculto: boolean; onSinAcceso: () => void }) {
  const [boleta, setBoleta] = useState('')
  const [accion, setAccion] = useState<'descargar' | 'enviar' | null>(null)
  const [porConfirmar, setPorConfirmar] = useState(false)
  const [aviso, setAviso] = useState<Aviso | null>(null)

  const limpia = boleta.trim()
  const valida = /^[A-Za-z0-9_-]{1,20}$/.test(limpia)
  const bloqueado = !valida || accion !== null

  async function ejecutar(nueva: 'descargar' | 'enviar') {
    if (bloqueado) return
    setPorConfirmar(false)
    setAviso(null)
    setAccion(nueva)
    try {
      const texto = nueva === 'descargar'
        ? `Se descargó ${await descargarExpediente(limpia, token)}.`
        : (await enviarExpediente(limpia, token)).mensaje
      setAviso({ tipo: 'ok', texto })
    } catch (error) {
      if (error instanceof AccesoDenegado) { onSinAcceso(); return }
      const texto = error instanceof Error && !(error instanceof TypeError)
        ? error.message : 'No se pudo conectar con el servidor.'
      setAviso({ tipo: 'error', texto })
    } finally {
      setAccion(null)
    }
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    void ejecutar('descargar')
  }

  return <section className="reportes-shell glass" hidden={oculto} aria-labelledby="reportes-title">
    <header className="reportes-header"><span className="chat-emblem"><FileText size={26} /></span>
      <div><h2 id="reportes-title">Reportes</h2><p>Expediente académico en PDF</p></div>
    </header>
    <form className="reportes-form" onSubmit={submit}>
      <label htmlFor="boleta">Boleta del estudiante</label>
      <input id="boleta" value={boleta} maxLength={20} autoComplete="off" placeholder="Ej. 2025000003" disabled={accion !== null}
        onChange={event => { setBoleta(event.target.value); setPorConfirmar(false); setAviso(null) }} />
      {limpia && !valida && <p className="reportes-ayuda">Usa solo letras, números, guiones y guiones bajos.</p>}
      <div className="reportes-botones">
        <button type="submit" disabled={bloqueado}><Download size={17} />{accion === 'descargar' ? 'Generando…' : 'Descargar PDF'}</button>
        <button type="button" className="primario" disabled={bloqueado} onClick={() => { setAviso(null); setPorConfirmar(true) }}>
          <Mail size={17} />{accion === 'enviar' ? 'Enviando…' : 'Enviar por correo'}
        </button>
      </div>
      {porConfirmar && <div className="reportes-confirmar" role="alertdialog" aria-label="Confirmar envío">
        <p>¿Enviar el expediente de la boleta <strong>{limpia}</strong> al correo registrado del estudiante?</p>
        <div className="reportes-botones">
          <button type="button" className="primario" onClick={() => void ejecutar('enviar')}>Sí, enviar</button>
          <button type="button" onClick={() => setPorConfirmar(false)}>Cancelar</button>
        </div>
      </div>}
      {aviso && <p className={`reportes-aviso ${aviso.tipo}`} role={aviso.tipo === 'error' ? 'alert' : 'status'}>{aviso.texto}</p>}
    </form>
  </section>
}
