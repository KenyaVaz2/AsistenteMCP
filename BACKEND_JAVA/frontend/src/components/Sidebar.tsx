import { BarChart3, BookOpen, CalendarDays, Database, GraduationCap, MessageCircle, Network, Server, Sparkles, UserRound, UsersRound } from 'lucide-react'
import type { CatalogoId } from '../lib/catalogos'

const navigation = [
  { label: 'Chat', icon: MessageCircle }, { label: 'Estudiantes', icon: UsersRound },
  { label: 'Profesores', icon: UserRound }, { label: 'Materias', icon: BookOpen },
  { label: 'Grupos', icon: UsersRound }, { label: 'Horarios', icon: CalendarDays },
  { label: 'Reportes', icon: BarChart3 },
]
const services = [
  { label: 'Agent', icon: Sparkles }, { label: 'MCP Server', icon: Network },
  { label: 'Ollama (Qwen3)', icon: Server }, { label: 'MySQL', icon: Database },
  { label: 'MongoDB', icon: Database },
]

export type Vista = 'chat' | 'reportes' | 'horarios' | CatalogoId
const vistas: Record<string, Vista> = {
  Chat: 'chat', Estudiantes: 'estudiantes', Profesores: 'profesores', Materias: 'materias',
  Grupos: 'grupos', Horarios: 'horarios', Reportes: 'reportes',
}

export function Sidebar({ vista, onNavigate }: { vista: Vista; onNavigate: (vista: Vista) => void }) {
  return <aside className="sidebar">
    <a className="brand" href="#chat" onClick={() => onNavigate('chat')} aria-label="MCP Academic, ir al chat">
      <span className="brand-mark"><GraduationCap size={43} strokeWidth={1.6} /></span>
      <span><strong>MCP Academic</strong><small>Datos. Contexto. Decisiones.</small></span>
    </a>
    <nav className="navigation" aria-label="Navegación principal">
      {navigation.map(({ label, icon: Icon }) => {
        const destino = vistas[label]
        return <button key={label}
          className={`nav-item ${destino === vista ? 'active' : ''}`} disabled={!destino}
          title={destino ? label : `${label} · Próximamente`}
          aria-current={destino === vista ? 'page' : undefined} onClick={() => destino && onNavigate(destino)}>
          <Icon size={23} /><span>{label}</span>
        </button>
      })}
    </nav>
    <details className="system-panel">
      <summary>Sistema</summary>
      <ul>{services.map(({ label, icon: Icon }) => <li key={label}><Icon size={15} /><span>{label}</span></li>)}</ul>
    </details>
  </aside>
}
