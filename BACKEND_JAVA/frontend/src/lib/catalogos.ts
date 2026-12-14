import { enc } from './datos'
import type { Registro } from './datos'

export type CatalogoId = 'estudiantes' | 'profesores' | 'materias' | 'grupos'

export interface Campo {
  nombre: string
  etiqueta: string
  tipo: 'texto' | 'numero' | 'programaClave' | 'programaId'
  /** Solo se escribe al registrar; al editar se muestra bloqueado. */
  soloAlta?: boolean
  ayuda?: string
}

export interface Catalogo {
  titulo: string
  subtitulo: string
  ruta: string
  idCampo: string
  columnas: { clave: string; etiqueta: string }[]
  campos: Campo[]
  busqueda: { etiqueta: string; placeholder: string; periodo?: boolean }
  /** PATCH: solo se envían los campos que cambiaron. */
  soloCambios?: boolean
  rutaDetalle: (clave: string, periodo: string) => string
  alta: string
  cambio: (fila: Registro) => { metodo: 'PATCH' | 'PUT'; ruta: string }
  baja: (fila: Registro) => string
}

const t = (valor: unknown) => (valor === null || valor === undefined ? '' : String(valor))

export const catalogos: Record<CatalogoId, Catalogo> = {
  estudiantes: {
    titulo: 'Estudiantes', subtitulo: 'Consulta, alta, cambio y baja de estudiantes',
    ruta: '/estudiantes', idCampo: 'boleta', soloCambios: true,
    columnas: [
      { clave: 'boleta', etiqueta: 'Boleta' }, { clave: 'nombre', etiqueta: 'Nombre' },
      { clave: 'correo', etiqueta: 'Correo' }, { clave: 'telefono', etiqueta: 'Teléfono' },
      { clave: 'programaAcademico', etiqueta: 'Programa' },
    ],
    campos: [
      { nombre: 'boleta', etiqueta: 'Boleta', tipo: 'texto', soloAlta: true },
      { nombre: 'nombre', etiqueta: 'Nombre', tipo: 'texto' },
      { nombre: 'correo', etiqueta: 'Correo', tipo: 'texto' },
      { nombre: 'telefono', etiqueta: 'Teléfono', tipo: 'texto' },
      { nombre: 'programaAcademico', etiqueta: 'Programa académico', tipo: 'programaClave' },
    ],
    busqueda: { etiqueta: 'Buscar por boleta', placeholder: 'Ej. 2025000001' },
    rutaDetalle: clave => `/estudiantes/${enc(clave)}`,
    alta: '/estudiantes/registrarEstudiante',
    cambio: fila => ({ metodo: 'PATCH', ruta: `/estudiantes/actualizarEstudiante/${enc(t(fila.boleta))}` }),
    baja: fila => `/estudiantes/eliminarEstudiante/${enc(t(fila.boleta))}`,
  },
  profesores: {
    titulo: 'Profesores', subtitulo: 'Consulta, alta, cambio y baja de profesores',
    ruta: '/profesores', idCampo: 'numeroEmpleado',
    columnas: [
      { clave: 'numeroEmpleado', etiqueta: 'No. empleado' }, { clave: 'nombre', etiqueta: 'Nombre' },
      { clave: 'correo', etiqueta: 'Correo' }, { clave: 'telefono', etiqueta: 'Teléfono' },
    ],
    campos: [
      { nombre: 'numeroEmpleado', etiqueta: 'No. de empleado', tipo: 'texto', soloAlta: true },
      { nombre: 'nombre', etiqueta: 'Nombre', tipo: 'texto' },
      { nombre: 'correo', etiqueta: 'Correo', tipo: 'texto' },
      { nombre: 'telefono', etiqueta: 'Teléfono', tipo: 'texto' },
    ],
    busqueda: { etiqueta: 'Buscar por número de empleado', placeholder: 'Ej. EMP001' },
    rutaDetalle: clave => `/profesores/${enc(clave)}`,
    alta: '/profesores',
    cambio: fila => ({ metodo: 'PUT', ruta: `/profesores/${enc(t(fila.numeroEmpleado))}` }),
    baja: fila => `/profesores/${enc(t(fila.numeroEmpleado))}`,
  },
  materias: {
    titulo: 'Materias', subtitulo: 'Consulta, alta, cambio y baja de materias',
    ruta: '/materias', idCampo: 'clave',
    columnas: [
      { clave: 'clave', etiqueta: 'Clave' }, { clave: 'nombre', etiqueta: 'Nombre' },
      { clave: 'creditos', etiqueta: 'Créditos' }, { clave: 'semestre', etiqueta: 'Semestre' },
      { clave: 'programaAcademico', etiqueta: 'Programa' },
    ],
    campos: [
      { nombre: 'clave', etiqueta: 'Clave', tipo: 'texto', soloAlta: true },
      { nombre: 'nombre', etiqueta: 'Nombre', tipo: 'texto' },
      { nombre: 'creditos', etiqueta: 'Créditos', tipo: 'numero' },
      { nombre: 'semestre', etiqueta: 'Semestre', tipo: 'numero' },
      { nombre: 'programaAcademicoId', etiqueta: 'Programa académico', tipo: 'programaId' },
    ],
    busqueda: { etiqueta: 'Buscar por clave', placeholder: 'Ej. ISC601' },
    rutaDetalle: clave => `/materias/${enc(clave)}`,
    alta: '/materias',
    cambio: fila => ({ metodo: 'PUT', ruta: `/materias/${enc(t(fila.clave))}` }),
    baja: fila => `/materias/${enc(t(fila.clave))}`,
  },
  grupos: {
    titulo: 'Grupos', subtitulo: 'Consulta, alta, cambio y baja de grupos (un grupo se identifica por clave y periodo)',
    ruta: '/grupos', idCampo: 'claveGrupo',
    columnas: [
      { clave: 'claveGrupo', etiqueta: 'Clave' }, { clave: 'periodo', etiqueta: 'Periodo' },
      { clave: 'semestre', etiqueta: 'Semestre' },
    ],
    campos: [
      { nombre: 'claveGrupo', etiqueta: 'Clave del grupo', tipo: 'texto', soloAlta: true },
      { nombre: 'periodo', etiqueta: 'Periodo', tipo: 'texto', soloAlta: true, ayuda: 'Formato AAAA-1 o AAAA-2' },
      { nombre: 'semestre', etiqueta: 'Semestre', tipo: 'numero' },
    ],
    busqueda: { etiqueta: 'Buscar por clave y periodo', placeholder: 'Ej. 3CM1', periodo: true },
    rutaDetalle: (clave, periodo) => `/grupos/${enc(clave)}?periodo=${enc(periodo)}`,
    alta: '/grupos',
    cambio: fila => ({ metodo: 'PUT', ruta: `/grupos/${enc(t(fila.claveGrupo))}?periodo=${enc(t(fila.periodo))}` }),
    baja: fila => `/grupos/${enc(t(fila.claveGrupo))}?periodo=${enc(t(fila.periodo))}`,
  },
}
