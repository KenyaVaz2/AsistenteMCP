import { useEffect, useRef, useState } from 'react'
import { BookOpen, LayoutGrid, Menu, UserRound, UsersRound, X } from 'lucide-react'
import type { LucideIcon } from 'lucide-react'
import { AccesoChat } from './components/AccesoChat'
import { Sidebar } from './components/Sidebar'
import type { Vista } from './components/Sidebar'
import { Reportes } from './components/Reportes'
import { Catalogo } from './components/Catalogo'
import { Horarios } from './components/Horarios'
import { catalogos } from './lib/catalogos'
import type { CatalogoId } from './lib/catalogos'
import { Chat } from './components/Chat'
import { ToolsPanel } from './components/ToolsPanel'
import { Examples } from './components/Examples'
import { AccesoDenegado, sendMessage } from './lib/api'
import type { Message } from './types'

const iconos: Record<CatalogoId, LucideIcon> = { estudiantes: UsersRound, profesores: UserRound, materias: BookOpen, grupos: UsersRound }

export default function App() {
  const [token, setToken] = useState<string | null>(null)
  const [messages, setMessages] = useState<Message[]>([])
  const [draft, setDraft] = useState('')
  const [pending, setPending] = useState(false)
  const [vista, setVista] = useState<Vista>('chat')
  const [drawer, setDrawer] = useState<'navigation' | 'tools' | null>(null)
  const dialog = useRef<HTMLDialogElement>(null)
  const inputRef = useRef<HTMLTextAreaElement>(null)
  const request = useRef<AbortController | null>(null)

  useEffect(() => () => request.current?.abort(), [])
  useEffect(() => {
    const handler = (event: KeyboardEvent) => { if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') { event.preventDefault(); inputRef.current?.focus() } }
    document.addEventListener('keydown', handler)
    return () => document.removeEventListener('keydown', handler)
  }, [])
  useEffect(() => { if (drawer) dialog.current?.showModal(); else dialog.current?.close() }, [drawer])

  function irA(destino: Vista) {
    setVista(destino)
    setDrawer(null)
    if (destino === 'chat') window.setTimeout(() => inputRef.current?.focus(), 0)
  }
  function chooseExample(text: string) {
    setVista('chat')
    setDraft(text)
    setDrawer(null)
    window.setTimeout(() => inputRef.current?.focus(), 0)
  }
  function reset() {
    request.current?.abort()
    request.current = null
    setPending(false)
    setMessages([])
    setDraft('')
    window.setTimeout(() => inputRef.current?.focus(), 0)
  }
  function cerrarAcceso() {
    reset()
    setDrawer(null)
    setVista('chat')
    setToken(null)
  }

  async function submit(text: string) {
    const trimmed = text.trim()
    if (!trimmed || !token || request.current) return
    const controller = new AbortController()
    request.current = controller
    setMessages(previous => [...previous, { id: crypto.randomUUID(), role: 'user', content: trimmed, time: new Date() }])
    setDraft('')
    setPending(true)
    const started = performance.now()
    try {
      const result = await sendMessage(trimmed, token, controller.signal)
      const duration = performance.now() - started
      if (request.current !== controller) return
      setMessages(previous => [...previous, { id: crypto.randomUUID(), role: 'assistant', content: result.response, toolUsed: result.toolUsed, duration, time: new Date() }])
    } catch (error) {
      if (controller.signal.aborted || request.current !== controller) return
      if (error instanceof AccesoDenegado) {
        cerrarAcceso()
        return
      }
      const content = error instanceof TypeError ? 'No pudimos conectar con el agente. Revisa la conexión y la disponibilidad del servicio antes de reintentar.' : error instanceof Error ? error.message : 'Ocurrió un error al enviar la solicitud.'
      setMessages(previous => [...previous, { id: crypto.randomUUID(), role: 'error', content, retryMessage: trimmed, time: new Date() }])
    } finally {
      if (request.current === controller) {
        request.current = null
        setPending(false)
        window.setTimeout(() => inputRef.current?.focus(), 0)
      }
    }
  }

  if (!token) return <AccesoChat onAcceso={setToken} />

  return <div className="app-layout">
    <div className="desktop-sidebar"><Sidebar vista={vista} onNavigate={irA} /></div>
    <main className="workspace">
      <div className="topbar"><button className="icon-button mobile-nav" aria-label="Abrir navegación" onClick={() => setDrawer('navigation')}><Menu size={21} /></button><button className="icon-button tools-toggle" aria-label="Abrir herramientas y ejemplos" onClick={() => setDrawer('tools')}><LayoutGrid size={21} /></button></div>
      <div className="workspace-grid">
        <header className="hero"><div className="eyebrow">AGENTE IA <span>·</span> MCP</div><h1>Tu asistente <span>académico,</span><br className="hero-break" /> potenciado por IA.</h1></header>

        {vista === 'chat' && <Chat messages={messages} pending={pending} draft={draft} onDraft={setDraft} onSend={submit} onReset={reset} onLogout={cerrarAcceso} inputRef={inputRef} />}
        {/* Se mantiene montado para no perder el resultado de un envío al cambiar de pantalla */}
        <Reportes token={token} oculto={vista !== 'reportes'} onSinAcceso={cerrarAcceso} />
        {vista in catalogos && <Catalogo key={vista} config={catalogos[vista as CatalogoId]} icono={iconos[vista as CatalogoId]} token={token} onSinAcceso={cerrarAcceso} />}
        {vista === 'horarios' && <Horarios token={token} onSinAcceso={cerrarAcceso} />}
        <aside className="right-panel" aria-label="Herramientas y ejemplos"><ToolsPanel /><Examples onSelect={chooseExample} disabled={pending} /></aside>
      </div>
    </main>
    <dialog className={`mobile-drawer ${drawer === 'navigation' ? 'navigation-drawer' : ''}`} ref={dialog} onCancel={() => setDrawer(null)} onClose={() => setDrawer(null)} onClick={event => { if (event.target === event.currentTarget) setDrawer(null) }}>
      <div className="drawer-content"><button className="icon-button drawer-close" onClick={() => setDrawer(null)} aria-label="Cerrar panel"><X size={20} /></button>
        {drawer === 'navigation' ? <Sidebar vista={vista} onNavigate={irA} /> : drawer === 'tools' ? <><ToolsPanel /><Examples onSelect={chooseExample} disabled={pending} /></> : null}
      </div>
    </dialog>
  </div>
}
