import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { ChevronLeft, ChevronRight, Eye, Pencil, Plus, Search, Trash2 } from 'lucide-react'
import type { LucideIcon } from 'lucide-react'
import { AccesoDenegado } from '../lib/api'
import { pedir } from '../lib/datos'
import type { Pagina, Registro } from '../lib/datos'
import type { Catalogo as Config } from '../lib/catalogos'

type Aviso = { tipo: 'ok' | 'error'; texto: string }
interface Programa { id: number; clave: string; nombre: string }
interface Formulario { modo: 'alta' | 'cambio'; fila?: Registro; inicial: Record<string, string>; valores: Record<string, string> }

const TAMANO = 20
const texto = (valor: unknown) => (valor === null || valor === undefined ? '' : String(valor))
const etiqueta = (clave: string) => clave.replace(/([A-Z])/g, ' $1').toLowerCase()

function Detalle({ datos, onCerrar }: { datos: Registro; onCerrar: () => void }) {
  const entradas = Object.entries(datos)
  return <div className="catalogo-detalle">
    <dl>{entradas.filter(([, v]) => !Array.isArray(v)).map(([clave, valor]) =>
      <div key={clave}><dt>{etiqueta(clave)}</dt><dd>{texto(valor) || '—'}</dd></div>)}</dl>
    {entradas.filter(([, v]) => Array.isArray(v)).map(([clave, valor]) => {
      const filas = valor as Registro[]
      return <div key={clave}><h3>{etiqueta(clave)}</h3>
        {filas.length === 0 ? <p className="reportes-ayuda">Sin registros.</p> : <div className="catalogo-tabla"><table>
          <thead><tr>{Object.keys(filas[0]).map(k => <th key={k}>{etiqueta(k)}</th>)}</tr></thead>
          <tbody>{filas.map((fila, i) => <tr key={i}>{Object.keys(filas[0]).map(k => <td key={k}>{texto(fila[k])}</td>)}</tr>)}</tbody>
        </table></div>}
      </div>
    })}
    <div className="reportes-botones"><button type="button" onClick={onCerrar}>Cerrar detalle</button></div>
  </div>
}

export function Catalogo({ config, icono: Icono, token, onSinAcceso }: {
  config: Config; icono: LucideIcon; token: string; onSinAcceso: () => void
}) {
  const [pagina, setPagina] = useState(0)
  const [datos, setDatos] = useState<Pagina<Registro> | null>(null)
  const [cargando, setCargando] = useState(true)
  const [version, setVersion] = useState(0)
  const [aviso, setAviso] = useState<Aviso | null>(null)
  const [ocupado, setOcupado] = useState(false)
  const [formulario, setFormulario] = useState<Formulario | null>(null)
  const [programas, setProgramas] = useState<Programa[]>([])
  const [porBorrar, setPorBorrar] = useState<Registro | null>(null)
  const [detalle, setDetalle] = useState<Registro | null>(null)
  const [clave, setClave] = useState('')
  const [periodo, setPeriodo] = useState('')

  function fallo(error: unknown) {
    if (error instanceof AccesoDenegado) { onSinAcceso(); return }
    setAviso({ tipo: 'error', texto: error instanceof Error && !(error instanceof TypeError)
      ? error.message : 'No se pudo conectar con el servidor.' })
  }

  useEffect(() => {
    let vigente = true
    setCargando(true)
    pedir<Pagina<Registro>>('GET', `${config.ruta}?pagina=${pagina}&tamano=${TAMANO}`, token)
      .then(r => { if (vigente) setDatos(r) })
      .catch(e => { if (vigente) fallo(e) })
      .finally(() => { if (vigente) setCargando(false) })
    return () => { vigente = false }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [config, pagina, version, token])

  async function asegurarProgramas(): Promise<Programa[]> {
    if (programas.length > 0) return programas
    const r = await pedir<Pagina<Programa>>('GET', '/programas-academicos?tamano=100', token)
    setProgramas(r.content)
    return r.content
  }

  async function abrir(modo: 'alta' | 'cambio', fila?: Registro) {
    setAviso(null); setPorBorrar(null)
    try {
      const lista = config.campos.some(c => c.tipo.startsWith('programa')) ? await asegurarProgramas() : []
      const valores: Record<string, string> = {}
      for (const campo of config.campos) {
        if (!fila) { valores[campo.nombre] = ''; continue }
        valores[campo.nombre] = campo.tipo === 'programaClave'
          ? lista.find(p => p.nombre === fila.programaAcademico || p.clave === fila.programaAcademico)?.clave ?? ''
          : texto(fila[campo.nombre])
      }
      setFormulario({ modo, fila, inicial: valores, valores: { ...valores } })
    } catch (error) { fallo(error) }
  }

  async function guardar(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!formulario || ocupado) return
    const { modo, fila, valores, inicial } = formulario
    const cuerpo: Record<string, string | number> = {}
    for (const campo of config.campos) {
      const valor = (valores[campo.nombre] ?? '').trim()
      if (!valor) { setAviso({ tipo: 'error', texto: `Completa el campo ${campo.etiqueta}.` }); return }
      if (modo === 'cambio' && config.soloCambios && valor === inicial[campo.nombre].trim()) continue
      cuerpo[campo.nombre] = campo.tipo === 'numero' || campo.tipo === 'programaId' ? Number(valor) : valor
    }
    if (Object.keys(cuerpo).length === 0) { setAviso({ tipo: 'error', texto: 'No hay cambios que guardar.' }); return }
    setOcupado(true); setAviso(null)
    try {
      if (modo === 'alta' || !fila) await pedir('POST', config.alta, token, cuerpo)
      else { const { metodo, ruta } = config.cambio(fila); await pedir(metodo, ruta, token, cuerpo) }
      setAviso({ tipo: 'ok', texto: modo === 'alta' ? 'Registro creado.' : 'Registro actualizado.' })
      setFormulario(null); setDetalle(null); setVersion(v => v + 1)
    } catch (error) { fallo(error) } finally { setOcupado(false) }
  }

  async function borrar(fila: Registro) {
    setOcupado(true); setAviso(null); setPorBorrar(null)
    try {
      await pedir('DELETE', config.baja(fila), token)
      setAviso({ tipo: 'ok', texto: 'Registro eliminado.' })
      setDetalle(null); setVersion(v => v + 1)
    } catch (error) { fallo(error) } finally { setOcupado(false) }
  }

  async function ver(ruta: string) {
    setOcupado(true); setAviso(null)
    try { setDetalle(await pedir<Registro>('GET', ruta, token)) }
    catch (error) { setDetalle(null); fallo(error) } finally { setOcupado(false) }
  }

  function buscar(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (!clave.trim() || ocupado) return
    if (config.busqueda.periodo && !/^\d{4}-[12]$/.test(periodo.trim())) {
      setAviso({ tipo: 'error', texto: 'El periodo debe tener formato AAAA-1 o AAAA-2.' }); return
    }
    void ver(config.rutaDetalle(clave.trim(), periodo.trim()))
  }

  const total = datos?.page.totalPages ?? 0
  return <section className="reportes-shell glass" aria-label={config.titulo}>
    <header className="reportes-header"><span className="chat-emblem"><Icono size={26} /></span>
      <div><h2>{config.titulo}</h2><p>{config.subtitulo}</p></div>
    </header>

    <div className="catalogo-barra">
      <form className="catalogo-buscar" onSubmit={buscar}>
        <input aria-label={config.busqueda.etiqueta} placeholder={config.busqueda.placeholder} value={clave}
          maxLength={50} autoComplete="off" onChange={e => setClave(e.target.value)} />
        {config.busqueda.periodo && <input aria-label="Periodo" placeholder="2026-2" value={periodo}
          maxLength={20} autoComplete="off" onChange={e => setPeriodo(e.target.value)} />}
        <button type="submit" disabled={!clave.trim() || ocupado}><Search size={17} />Buscar</button>
      </form>
      <button type="button" className="primario" disabled={ocupado} onClick={() => void abrir('alta')}>
        <Plus size={17} />Nuevo
      </button>
    </div>

    {aviso && <p className={`reportes-aviso ${aviso.tipo}`} role={aviso.tipo === 'error' ? 'alert' : 'status'}>{aviso.texto}</p>}

    {formulario && <form className="reportes-form catalogo-form" onSubmit={event => void guardar(event)}>
      <h3>{formulario.modo === 'alta' ? `Nuevo registro de ${config.titulo.toLowerCase()}` : 'Editar registro'}</h3>
      {config.campos.map(campo => {
        const id = `campo-${campo.nombre}`
        const valor = formulario.valores[campo.nombre] ?? ''
        const cambiar = (nuevo: string) => setFormulario({ ...formulario, valores: { ...formulario.valores, [campo.nombre]: nuevo } })
        const bloqueado = ocupado || (formulario.modo === 'cambio' && campo.soloAlta)
        return <div key={campo.nombre} className="catalogo-campo">
          <label htmlFor={id}>{campo.etiqueta}</label>
          {campo.tipo.startsWith('programa')
            ? <select id={id} value={valor} disabled={bloqueado} onChange={e => cambiar(e.target.value)}>
                <option value="">Selecciona…</option>
                {programas.map(p => <option key={p.id} value={campo.tipo === 'programaId' ? String(p.id) : p.clave}>{p.clave} · {p.nombre}</option>)}
              </select>
            : <input id={id} type={campo.tipo === 'numero' ? 'number' : 'text'} min={campo.tipo === 'numero' ? 1 : undefined}
                value={valor} disabled={bloqueado} autoComplete="off" onChange={e => cambiar(e.target.value)} />}
          {campo.ayuda && <small className="reportes-ayuda">{campo.ayuda}</small>}
        </div>
      })}
      <div className="reportes-botones">
        <button type="submit" className="primario" disabled={ocupado}>{ocupado ? 'Guardando…' : 'Guardar'}</button>
        <button type="button" disabled={ocupado} onClick={() => setFormulario(null)}>Cancelar</button>
      </div>
    </form>}

    {porBorrar && <div className="reportes-confirmar" role="alertdialog" aria-label="Confirmar baja">
      <p>¿Eliminar <strong>{texto(porBorrar[config.idCampo])}</strong>? Esta acción modifica la base de datos real.</p>
      <div className="reportes-botones">
        <button type="button" className="primario" onClick={() => void borrar(porBorrar)}>Sí, eliminar</button>
        <button type="button" onClick={() => setPorBorrar(null)}>Cancelar</button>
      </div>
    </div>}

    {detalle && <Detalle datos={detalle} onCerrar={() => setDetalle(null)} />}

    <div className="catalogo-tabla" aria-busy={cargando}>
      <table>
        <thead><tr>{config.columnas.map(c => <th key={c.clave}>{c.etiqueta}</th>)}<th>Acciones</th></tr></thead>
        <tbody>
          {datos?.content.map(fila => <tr key={texto(fila.id)}>
            {config.columnas.map(c => <td key={c.clave}>{texto(fila[c.clave])}</td>)}
            <td className="catalogo-acciones">
              <button type="button" title="Ver" aria-label="Ver" disabled={ocupado}
                onClick={() => void ver(config.rutaDetalle(texto(fila[config.idCampo]), texto(fila.periodo)))}><Eye size={16} /></button>
              <button type="button" title="Editar" aria-label="Editar" disabled={ocupado}
                onClick={() => void abrir('cambio', fila)}><Pencil size={16} /></button>
              <button type="button" title="Eliminar" aria-label="Eliminar" disabled={ocupado}
                onClick={() => { setFormulario(null); setPorBorrar(fila) }}><Trash2 size={16} /></button>
            </td>
          </tr>)}
          {!cargando && datos?.content.length === 0 && <tr><td colSpan={config.columnas.length + 1}>Sin registros.</td></tr>}
          {cargando && <tr><td colSpan={config.columnas.length + 1}>Cargando…</td></tr>}
        </tbody>
      </table>
    </div>

    {datos && total > 0 && <nav className="catalogo-paginas" aria-label="Paginación">
      <button type="button" disabled={pagina === 0 || cargando} onClick={() => setPagina(p => p - 1)}><ChevronLeft size={17} />Anterior</button>
      <span>Página {pagina + 1} de {total} · {datos.page.totalElements} registros</span>
      <button type="button" disabled={pagina + 1 >= total || cargando} onClick={() => setPagina(p => p + 1)}>Siguiente<ChevronRight size={17} /></button>
    </nav>}
  </section>
}
