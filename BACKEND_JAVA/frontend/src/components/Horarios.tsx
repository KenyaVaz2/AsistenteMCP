import { useState } from 'react'
import type { FormEvent } from 'react'
import { CalendarDays } from 'lucide-react'
import { AccesoDenegado } from '../lib/api'
import { enc, pedir } from '../lib/datos'

interface Bloque {
  claveMateria: string; materia: string; claveGrupo: string; profesor: string
  dia: string; horaInicio: string; horaFin: string; salon: string; tipoSalon: string
}
interface Horario { boleta: string; nombre: string; periodo: string; horario: Bloque[] }
type Aviso = { tipo: 'ok' | 'error'; texto: string }

export function Horarios({ token, onSinAcceso }: { token: string; onSinAcceso: () => void }) {
  const [boleta, setBoleta] = useState('')
  const [periodo, setPeriodo] = useState('')
  const [resultado, setResultado] = useState<Horario | null>(null)
  const [cargando, setCargando] = useState(false)
  const [aviso, setAviso] = useState<Aviso | null>(null)

  const boletaLimpia = boleta.trim()
  const periodoLimpio = periodo.trim()
  const valido = /^[A-Za-z0-9_-]{1,20}$/.test(boletaLimpia) && /^\d{4}-[12]$/.test(periodoLimpio)

  async function consultar(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!valido || cargando) return
    setCargando(true); setAviso(null); setResultado(null)
    try {
      setResultado(await pedir<Horario>('GET', `/horarios/${enc(boletaLimpia)}?periodo=${enc(periodoLimpio)}`, token))
    } catch (error) {
      if (error instanceof AccesoDenegado) { onSinAcceso(); return }
      setAviso({ tipo: 'error', texto: error instanceof Error && !(error instanceof TypeError)
        ? error.message : 'No se pudo conectar con el servidor.' })
    } finally { setCargando(false) }
  }

  return <section className="reportes-shell glass" aria-label="Horarios">
    <header className="reportes-header"><span className="chat-emblem"><CalendarDays size={26} /></span>
      <div><h2>Horarios</h2><p>Horario de un estudiante en un periodo</p></div>
    </header>
    <form className="reportes-form" onSubmit={event => void consultar(event)}>
      <label htmlFor="horario-boleta">Boleta del estudiante</label>
      <input id="horario-boleta" value={boleta} maxLength={20} autoComplete="off" placeholder="Ej. 2025000001"
        disabled={cargando} onChange={e => setBoleta(e.target.value)} />
      <label htmlFor="horario-periodo">Periodo</label>
      <input id="horario-periodo" value={periodo} maxLength={20} autoComplete="off" placeholder="Ej. 2026-2"
        disabled={cargando} onChange={e => setPeriodo(e.target.value)} />
      {periodoLimpio && !/^\d{4}-[12]$/.test(periodoLimpio) && <p className="reportes-ayuda">Formato AAAA-1 o AAAA-2.</p>}
      <div className="reportes-botones">
        <button type="submit" className="primario" disabled={!valido || cargando}>{cargando ? 'Consultando…' : 'Ver horario'}</button>
      </div>
    </form>
    {aviso && <p className={`reportes-aviso ${aviso.tipo}`} role="alert">{aviso.texto}</p>}
    {resultado && <div>
      <p><strong>{resultado.nombre}</strong> · boleta {resultado.boleta} · periodo {resultado.periodo}</p>
      {resultado.horario.length === 0 ? <p className="reportes-ayuda">Sin horario en ese periodo.</p> : <div className="catalogo-tabla"><table>
        <thead><tr><th>Día</th><th>Inicio</th><th>Fin</th><th>Materia</th><th>Grupo</th><th>Profesor</th><th>Salón</th></tr></thead>
        <tbody>{resultado.horario.map((b, i) => <tr key={i}>
          <td>{b.dia}</td><td>{b.horaInicio.slice(0, 5)}</td><td>{b.horaFin.slice(0, 5)}</td>
          <td>{b.claveMateria} · {b.materia}</td><td>{b.claveGrupo}</td><td>{b.profesor}</td><td>{b.salon} ({b.tipoSalon})</td>
        </tr>)}</tbody>
      </table></div>}
    </div>}
  </section>
}
