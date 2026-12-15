#!/usr/bin/env python3
"""Genera el diccionario de datos (Markdown, JSON y PDF) a partir de las fuentes reales:
- tablas: el DDL de entrega/script_asistente_mcp.sql;
- colecciones: los validadores $jsonSchema de scripts/atlas/esquema_mongodb.json.
Solo se agregan las descripciones (abajo). No se conecta a ninguna base de datos.

Uso: python3 docs/diccionario/generar.py     (desde BACKEND_JAVA; requiere pdflatex)"""
import json
import re
import shutil
import subprocess
import tempfile
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[2]
SQL = RAIZ / "entrega" / "script_asistente_mcp.sql"
ESQUEMA = RAIZ / "scripts" / "atlas" / "esquema_mongodb.json"
LOGOS = RAIZ / "entrega" / "informe" / "imagenes"
SALIDA = RAIZ / "docs"

# ------------------------------------------------------------------ descripciones
TABLAS = {
    "programas_academicos": ("Carreras o programas que ofrece la escuela.", {
        "id": "Identificador interno.", "nombre": "Nombre del programa académico.",
        "clave": "Clave corta del programa (por ejemplo, ISC).",
        "creditos_totales": "Créditos necesarios para concluir el programa."}),
    "estudiantes": ("Personas inscritas en la escuela.", {
        "id": "Identificador interno (es el que usan las colecciones de MongoDB como estudiante_id).",
        "programa_academico_id": "Programa en el que está inscrito.",
        "boleta": "Número de boleta, identificador institucional del estudiante.",
        "nombre": "Nombre completo.", "correo": "Correo electrónico. Los datos sintéticos usan el dominio alumno.mx.",
        "telefono": "Teléfono de contacto."}),
    "materias": ("Asignaturas del plan de estudios de cada programa.", {
        "id": "Identificador interno.", "programa_academico_id": "Programa al que pertenece la materia.",
        "clave": "Clave de la materia.", "nombre": "Nombre de la materia.",
        "creditos": "Créditos que otorga.", "semestre": "Semestre del plan de estudios en que se cursa."}),
    "profesores": ("Personal docente.", {
        "id": "Identificador interno.", "numero_empleado": "Número de empleado.",
        "nombre": "Nombre completo.", "correo": "Correo electrónico.", "telefono": "Teléfono de contacto."}),
    "salones": ("Espacios donde se imparten las clases.", {
        "id": "Identificador interno.", "numero": "Clave del salón (por ejemplo, S001).",
        "capacidad": "Número de lugares.", "tipo": "Tipo de espacio (AULA o LABORATORIO)."}),
    "grupos": ("Grupos escolares de un periodo.", {
        "id": "Identificador interno.", "clave_grupo": "Clave del grupo (por ejemplo, 1CM1).",
        "periodo": "Periodo escolar con formato AAAA-1 o AAAA-2 (por ejemplo, 2025-1).",
        "semestre": "Semestre que cursa el grupo."}),
    "grupos_materia": ("Materia impartida a un grupo por un profesor (la «oferta»). Es lo que se inscribe y lo que se evalúa.", {
        "id": "Identificador interno (grupo_materia_id en MongoDB).", "grupo_id": "Grupo al que se imparte.",
        "materia_id": "Materia que se imparte.", "profesor_id": "Profesor que la imparte.",
        "cupo": "Lugares disponibles en el grupo."}),
    "horarios": ("Bloques de día y hora en que se imparte una materia de un grupo.", {
        "id": "Identificador interno.", "grupo_materia_id": "Materia de grupo a la que pertenece el bloque.",
        "salon_id": "Salón donde se imparte.", "dia": "Día de la semana (LUNES a VIERNES).",
        "hora_inicio": "Hora de inicio.", "hora_fin": "Hora de término (al menos 90 minutos después del inicio)."}),
    "inscripciones": ("Inscripción de un estudiante a una materia de grupo.", {
        "id": "Identificador interno.", "estudiante_id": "Estudiante inscrito.",
        "grupo_materia_id": "Materia de grupo a la que se inscribe.", "fecha_inscripcion": "Fecha de la inscripción.",
        "estado": "ACTIVA o INACTIVA (una baja deja la inscripción inactiva)."}),
    "archivos": ("Archivos (PDF, JPG o PNG) que se guardan para un estudiante.", {
        "id": "Identificador interno.", "estudiante_id": "Estudiante dueño del archivo.",
        "nombre": "Nombre original del archivo.", "tipo_mime": "Tipo de contenido (por ejemplo, application/pdf).",
        "tamano": "Tamaño en bytes.", "contenido": "Bytes del archivo.", "fecha_subida": "Fecha y hora en que se subió."}),
}

COLECCIONES = {
    "evaluaciones": "Evaluaciones de un estudiante en una materia de grupo, periodo e intento. Un documento por combinación.",
    "historial_academico": "Resultado de cada materia cursada, agrupado por periodo. Un documento por estudiante.",
    "trayectoria_academica": "Eventos de la vida académica (altas, bajas, recursamientos). Un documento por estudiante; la aplicación no la consulta.",
}
CAMPOS = {  # ruta (sin los []) -> descripción
    "estudiante_id": "Identificador del estudiante (estudiantes.id en YugabyteDB).",
    "grupo_materia_id": "Materia de grupo (grupos_materia.id).", "materia_id": "Materia (materias.id).",
    "grupo_id": "Grupo (grupos.id).", "profesor_id": "Profesor (profesores.id).",
    "periodo": "Periodo escolar, formato AAAA-1 o AAAA-2.", "intento": "Número de intento (1 la primera vez; mayor si se recursa).",
    "evaluaciones": "Componentes de la evaluación.", "evaluaciones.tipo": "Tipo de componente.",
    "evaluaciones.nombre": "Nombre del componente.", "evaluaciones.calificacion": "Calificación del componente (0 a 10).",
    "evaluaciones.ponderacion": "Porcentaje que pesa en la calificación final (0 a 100).",
    "evaluaciones.fecha": "Fecha de la evaluación.", "evaluaciones.observaciones": "Comentarios del profesor.",
    "evaluaciones.detalles": "Datos adicionales de estructura libre.", "evaluaciones.entregables": "Archivos o trabajos entregados.",
    "evaluaciones.entregables.nombre": "Nombre del entregable.", "evaluaciones.entregables.tipo": "Tipo del entregable.",
    "evaluaciones.entregables.referencia": "Referencia o ubicación del entregable.",
    "calificacion_final": "Calificación final de la materia (0 a 10).",
    "fecha_creacion": "Fecha en que se creó el documento.", "fecha_actualizacion": "Fecha de la última modificación.",
    "periodos": "Periodos cursados.", "periodos.periodo": "Periodo escolar.", "periodos.semestre": "Semestre cursado en ese periodo.",
    "periodos.materias": "Materias cursadas en el periodo.",
    "periodos.materias.grupo_materia_id": "Materia de grupo (grupos_materia.id).",
    "periodos.materias.materia_id": "Materia (materias.id).", "periodos.materias.grupo_id": "Grupo (grupos.id).",
    "periodos.materias.profesor_id": "Profesor (profesores.id).",
    "periodos.materias.calificacion": "Calificación obtenida (0 a 10).", "periodos.materias.estado": "Resultado de la materia.",
    "periodos.materias.tipo_curso": "Si se cursó por primera vez o como recursamiento.",
    "periodos.materias.intento": "Número de intento.", "periodos.materias.fecha_cierre": "Fecha de cierre del acta.",
    "periodos.materias.observaciones": "Comentarios.",
    "eventos": "Eventos de la trayectoria.", "eventos.tipo": "Tipo de evento.", "eventos.fecha": "Fecha del evento.",
    "eventos.periodo": "Periodo escolar.", "eventos.grupo_materia_id": "Materia de grupo (grupos_materia.id).",
    "eventos.materia_id": "Materia (materias.id).", "eventos.grupo_id": "Grupo (grupos.id).",
    "eventos.profesor_id": "Profesor (profesores.id).", "eventos.calificacion": "Calificación asociada (0 a 10).",
    "eventos.motivo": "Motivo del evento (por ejemplo, de una baja).", "eventos.observaciones": "Comentarios.",
    "eventos.detalles": "Datos adicionales de estructura libre.",
}
TIPOS_BSON = {"int": "int", "string": "string", "double": "double", "date": "date", "object": "objeto",
              "array": "arreglo"}


# ------------------------------------------------------------------ lectura del DDL
def separar(cuerpo):
    partes, nivel, actual = [], 0, ""
    for c in cuerpo:
        nivel += c == "("
        nivel -= c == ")"
        if c == "," and nivel == 0:
            partes.append(actual.strip())
            actual = ""
        else:
            actual += c
    if actual.strip():
        partes.append(actual.strip())
    return partes


def leer_tablas():
    texto = SQL.read_text(encoding="utf-8")
    tablas = {}
    enumerados = dict(re.findall(r"CREATE TYPE (\w+) AS ENUM \(([^)]*)\)", texto))
    for m in re.finditer(r"CREATE TABLE (\w+) \((.*?)\n\);", texto, re.S):
        nombre, cuerpo = m.group(1), re.sub(r"--[^\n]*", "", m.group(2))
        columnas, restricciones = [], []
        for parte in separar(cuerpo):
            parte = " ".join(parte.split())
            if parte.startswith(("PRIMARY KEY", "CONSTRAINT")):
                restricciones.append(parte)
                continue
            col, resto = parte.split(" ", 1)
            nulo = "No" if "NOT NULL" in resto else "Sí"
            tipo = re.split(r" GENERATED| NOT NULL| DEFAULT", resto)[0].strip()
            if tipo in enumerados:
                tipo = f"{tipo} (enumerado)"
            extra = []
            if "GENERATED" in resto:
                extra.append("autonumérico")
            d = re.search(r"DEFAULT (\S+)", resto.replace("GENERATED BY DEFAULT AS IDENTITY", ""))
            if d:
                extra.append(f"valor por omisión {d.group(1)}")
            columnas.append({"col": col, "tipo": tipo, "nulo": nulo, "extra": extra, "pk": False, "uq": False, "fk": None})
        for r in restricciones:
            if r.startswith("PRIMARY KEY"):
                for c in re.findall(r"\w+", r[len("PRIMARY KEY"):]):
                    next(x for x in columnas if x["col"] == c)["pk"] = True
            m2 = re.search(r"UNIQUE \(([^)]*)\)", r)
            if m2 and "," not in m2.group(1):
                next(x for x in columnas if x["col"] == m2.group(1).strip())["uq"] = True
            m3 = re.search(r"FOREIGN KEY \((\w+)\) REFERENCES (\w+) \((\w+)\)", r)
            if m3:
                next(x for x in columnas if x["col"] == m3.group(1))["fk"] = f"{m3.group(2)}.{m3.group(3)}"
        for c in columnas:                      # una llave primaria nunca admite nulos
            if c["pk"]:
                c["nulo"] = "No"
        notas = []
        for r in restricciones:
            m2 = re.search(r"UNIQUE \(([^)]*,[^)]*)\)", r)
            if m2:
                notas.append(f"Combinación única: ({m2.group(1)}).")
            m4 = re.search(r"CHECK \((.*)\)$", r)
            if m4:
                notas.append(f"Regla CHECK: {m4.group(1)}.")
        if any(c["fk"] for c in columnas):
            notas.append("Llaves foráneas con ON DELETE RESTRICT (no se puede borrar un registro que otros usan) y ON UPDATE CASCADE.")
        tablas[nombre] = (columnas, notas)
    return tablas


def llave(c):
    partes = (["PK"] if c["pk"] else []) + (["Único"] if c["uq"] else []) + ([f"FK → {c['fk']}"] if c["fk"] else [])
    return ", ".join(partes + c["extra"]) or "—"


# ------------------------------------------------------------------ lectura del esquema de MongoDB
def numero(x):
    return (x.get("$numberInt") or x.get("$numberDouble") or x.get("$numberLong")) if isinstance(x, dict) else x


def aplanar(esq, ruta, obligatorio, filas):
    tipo = esq.get("bsonType")
    if isinstance(tipo, list):
        tipo = "double" if "double" in tipo else tipo[0]
    if tipo is None and "enum" in esq:
        tipo = "string"
    reglas = []
    if "enum" in esq:
        reglas.append("Valores: " + ", ".join(esq["enum"]))
    if "pattern" in esq:
        reglas.append("Formato AAAA-1 o AAAA-2" if esq["pattern"] == "^[0-9]{4}-[12]$" else f"Patrón {esq['pattern']}")
    if "minimum" in esq or "maximum" in esq:
        reglas.append(f"Rango {numero(esq.get('minimum', '…'))} a {numero(esq.get('maximum', '…'))}"
                      if "maximum" in esq else f"Mínimo {numero(esq['minimum'])}")
    limpio = ruta.replace("[]", "")
    if ruta:
        filas.append({"campo": ruta, "tipo": TIPOS_BSON.get(tipo, str(tipo)), "req": obligatorio,
                      "reglas": "; ".join(reglas) or "—", "desc": CAMPOS.get(limpio, "")})
    for k, v in esq.get("properties", {}).items():
        aplanar(v, f"{ruta}.{k}" if ruta else k, k in esq.get("required", []), filas)
    if "items" in esq and esq["items"].get("bsonType") == "object":
        for k, v in esq["items"].get("properties", {}).items():
            aplanar(v, f"{ruta}[].{k}", k in esq["items"].get("required", []), filas)
    elif "items" in esq:
        aplanar(esq["items"], ruta + "[]", True, filas)


def leer_colecciones():
    out = {}
    for c in json.loads(ESQUEMA.read_text(encoding="utf-8"))["colecciones"]:
        filas = [{"campo": "_id", "tipo": "ObjectId", "req": True, "reglas": "Generado por MongoDB",
                  "desc": "Identificador del documento."}]
        aplanar(c["opciones"]["validator"]["$jsonSchema"], "", True, filas)
        indices = []
        for i in c["indices"]:
            if i["name"] == "_id_":
                continue
            claves = ", ".join(k for k in i["key"])
            indices.append((i["name"], claves, bool(i.get("unique"))))
        out[c["nombre"]] = (filas, indices)
    return out


# ------------------------------------------------------------------ salida
def md_tablas(tablas):
    s = ""
    for nombre, (columnas, notas) in tablas.items():
        desc, cols = TABLAS[nombre]
        s += f"### `{nombre}`\n\n{desc}\n\n| Columna | Tipo | ¿Nulo? | Llave o restricción | Descripción |\n|---|---|---|---|---|\n"
        for c in columnas:
            s += f"| `{c['col']}` | {c['tipo']} | {c['nulo']} | {llave(c)} | {cols[c['col']]} |\n"
        s += "".join(f"\n- {n}" for n in notas) + "\n\n"
    return s


def md_er(tablas):
    """Diagrama entidad-relación en Mermaid (GitHub lo dibuja) a partir de las llaves foráneas del DDL."""
    s = "```mermaid\nerDiagram\n"
    for nombre, (columnas, _) in tablas.items():
        for c in columnas:
            if c["fk"]:
                s += f'    {c["fk"].split(".")[0]} ||--o{{ {nombre} : "{c["col"]}"\n'
    for nombre, (columnas, _) in tablas.items():
        s += f"    {nombre} {{\n"
        for c in columnas:
            llave_er = "PK" if c["pk"] else "FK" if c["fk"] else "UK" if c["uq"] else ""
            tipo = c["tipo"].replace(" (enumerado)", "")
            s += f"        {tipo} {c['col']}{' ' + llave_er if llave_er else ''}\n"
        s += "    }\n"
    return s + "```\n\n"


def a_json(tablas, colecciones):
    """Mismo contenido del diccionario en JSON (para leerlo desde un programa)."""
    relacional = []
    for nombre, (columnas, notas) in tablas.items():
        desc, cols = TABLAS[nombre]
        relacional.append({
            "tabla": nombre, "descripcion": desc,
            "columnas": [{"nombre": c["col"], "tipo": c["tipo"].replace(" (enumerado)", ""),
                          "enumerado": c["tipo"].endswith("(enumerado)"), "admiteNulo": c["nulo"] == "Sí",
                          "llavePrimaria": c["pk"], "unico": c["uq"],
                          "llaveForanea": c["fk"], "autonumerico": "autonumérico" in c["extra"],
                          "descripcion": cols[c["col"]]} for c in columnas],
            "restricciones": notas})
    documental = []
    for nombre, (filas, indices) in colecciones.items():
        documental.append({
            "coleccion": nombre, "descripcion": COLECCIONES[nombre],
            "campos": [{"campo": f["campo"], "tipo": f["tipo"], "obligatorio": f["req"],
                        "reglas": None if f["reglas"] == "—" else f["reglas"], "descripcion": f["desc"]} for f in filas],
            "indices": [{"nombre": n, "campos": c.split(", "), "unico": u} for n, c, u in indices]})
    return {"proyecto": "AsistenteMCP", "datos": "sintéticos",
            "fuentes": {"relacional": "entrega/script_asistente_mcp.sql (DDL)",
                        "documental": "scripts/atlas/esquema_mongodb.json ($jsonSchema)"},
            "baseRelacional": {"motor": "YugabyteDB (YSQL)", "baseDeDatos": "asistente_mcp", "tablas": relacional},
            "baseDocumental": {"motor": "MongoDB Atlas", "baseDeDatos": "escuela", "colecciones": documental},
            "referenciasLogicas": "Los documentos de MongoDB guardan estudiante_id, materia_id, grupo_id, "
                                  "grupo_materia_id y profesor_id de la base relacional; la aplicación valida esa integridad al leer."}


def md_colecciones(colecciones):
    s = ""
    for nombre, (filas, indices) in colecciones.items():
        s += f"### `{nombre}`\n\n{COLECCIONES[nombre]}\n\n| Campo | Tipo | ¿Obligatorio? | Reglas | Descripción |\n|---|---|---|---|---|\n"
        for f in filas:
            s += f"| `{f['campo']}` | {f['tipo']} | {'Sí' if f['req'] else 'No'} | {f['reglas']} | {f['desc']} |\n"
        s += "\nÍndices (además de `_id`):\n\n" + "".join(
            f"- `{n}`: {c}{' (único)' if u else ''}\n" for n, c, u in indices) + "\n"
    return s


INTRO = ("Describe las 10 tablas de YugabyteDB (`asistente_mcp`) y las 3 colecciones de MongoDB Atlas (`escuela`). "
         "Las tablas se leen del DDL del script SQL de la entrega y las colecciones, de los validadores `$jsonSchema` "
         "de la base, de modo que los tipos y las restricciones son los reales. Los datos son sintéticos.\n\n"
         "Las dos bases se relacionan solo por referencia lógica: los documentos de MongoDB guardan los `id` de "
         "estudiantes, materias, grupos, grupos_materia y profesores de la base relacional; ningún motor garantiza esa "
         "integridad, la aplicación la valida al leer.\n\n"
         "El diagrama entidad-relación de las 10 tablas está en el informe (Figura del diagrama de la base relacional).\n")


def esc(t):
    t = t.replace("\\", r"\textbackslash{}")
    for a, b in (("$", r"\$"), ("&", r"\&"), ("%", r"\%"), ("_", r"\_"), ("#", r"\#"), ("→", r"$\rightarrow$"), ("≥", r"$\geq$")):
        t = t.replace(a, b)
    return t


def tt(texto):
    """Texto en monoespaciado que puede partirse tras punto o guion bajo."""
    return "\\texttt{" + esc(texto).replace(".", ".\\allowbreak{}").replace("\\_", "\\_\\allowbreak{}") + "}"


def tex_tabla(cabeceras, anchos, filas):
    cols = "".join(f">{{\\raggedright\\arraybackslash}}p{{{a}\\textwidth}}" for a in anchos)
    s = "\\setlength{\\tabcolsep}{3pt}\n" + f"\\begin{{longtable}}{{{cols}}}\n\\toprule\n" + " & ".join(f"\\textbf{{{h}}}" for h in cabeceras) + " \\\\\n\\midrule\n\\endhead\n"
    for f in filas:
        s += " & ".join(f for f in f) + " \\\\\n"
    return s + "\\bottomrule\n\\end{longtable}\n"


def tex_cuerpo(tablas, colecciones):
    s = "\\section{Base relacional: YugabyteDB}\n"
    for nombre, (columnas, notas) in tablas.items():
        desc, cols = TABLAS[nombre]
        s += f"\\subsection*{{\\texttt{{{esc(nombre)}}}}}\n{esc(desc)}\\par\\smallskip\n{{\\footnotesize\n"
        filas = [[tt(c["col"]), esc(c["tipo"]), c["nulo"], esc(llave(c)), esc(cols[c["col"]])] for c in columnas]
        s += tex_tabla(["Columna", "Tipo", "¿Nulo?", "Llave o restricción", "Descripción"], [0.17, 0.14, 0.07, 0.2, 0.34], filas)
        s += "}\n" + "".join(f"\\par\\noindent{{\\footnotesize {esc(n)}}}\n" for n in notas) + "\n"
    s += "\\section{Base documental: MongoDB Atlas}\n"
    for nombre, (filas, indices) in colecciones.items():
        s += f"\\subsection*{{\\texttt{{{esc(nombre)}}}}}\n{esc(COLECCIONES[nombre])}\\par\\smallskip\n{{\\footnotesize\n"
        tf = [[tt(f["campo"]), esc(f["tipo"]), "Sí" if f["req"] else "No", esc(f["reglas"]), esc(f["desc"])] for f in filas]
        s += tex_tabla(["Campo", "Tipo", "¿Oblig.?", "Reglas", "Descripción"], [0.30, 0.07, 0.07, 0.22, 0.26], tf)
        s += "}\n\\noindent{\\footnotesize Índices (además de \\texttt{\\_id}):}\\par\n" + "".join(
            f"\\noindent\\hspace*{{0.5cm}}{{\\footnotesize {tt(n)}: {tt(c)}{' (único)' if u else ''}}}\\par\n"
            for n, c, u in indices) + "\n"
    return s


def tex_anexo(tablas, colecciones):
    """Anexo para el informe (usa sus propios estilos de seccion). Se escribe solo si existe entrega/informe."""
    intro = INTRO.replace("`", "").replace(
        "El diagrama entidad-relación de las 10 tablas está en el informe (Figura del diagrama de la base relacional).",
        "El diagrama entidad-relación de las 10 tablas es la Figura @@REF@@.")
    intro = esc(intro).replace("@@REF@@", "\\ref{fig:er}").replace("\n\n", "\n\n")
    s = "\\section{\\color{colorIPN}{Anexo: diccionario de datos}}\n\\label{sec:diccionario}\n\n" + intro + "\n\n"
    cuerpo = tex_cuerpo(tablas, colecciones)
    cuerpo = cuerpo.replace("\\section{Base relacional: YugabyteDB}", "\\subsection{\\color{colorESCOM}{Base relacional: YugabyteDB}}")
    cuerpo = cuerpo.replace("\\section{Base documental: MongoDB Atlas}", "\\subsection{\\color{colorESCOM}{Base documental: MongoDB Atlas}}")
    cuerpo = cuerpo.replace("\\subsection*{", "\\subsubsection*{")
    return s + cuerpo


PREAMBULO = r"""\documentclass[10pt,a4paper]{article}
\usepackage[left=1.8cm,right=1.8cm,top=2.2cm,bottom=2cm]{geometry}
\usepackage[utf8]{inputenc}
\usepackage[T1]{fontenc}
\usepackage[spanish,es-noquoting]{babel}
\usepackage[dvipsnames]{xcolor}
\usepackage{graphicx,fancyhdr,titlesec,longtable,booktabs,amssymb,array}
\usepackage[hidelinks]{hyperref}
\definecolor{colorIPN}{rgb}{0.5,0.0,0.13}
\definecolor{colorESCOM}{rgb}{0.0,0.5,1.0}
\titleformat{\section}{\Large\bfseries\color{colorIPN}}{}{0em}{}
\pagestyle{fancy}\fancyhf{}
\renewcommand{\headrulewidth}{0.4pt}
\fancyhead[L]{\small\color{colorIPN}AsistenteMCP -- Diccionario de datos}
\fancyhead[R]{\small\color{colorIPN}7CM2}
\fancyfoot[C]{\thepage}
\setlength{\parindent}{0pt}
\renewcommand{\arraystretch}{1.15}
\begin{document}
\noindent
\begin{minipage}[c]{0.15\textwidth}\includegraphics[height=2cm,keepaspectratio]{IPN.png}\end{minipage}\hfill
\begin{minipage}[c]{0.62\textwidth}\centering
{\large\bfseries\color{colorIPN} INSTITUTO POLITÉCNICO NACIONAL\par}\vspace{2pt}
{\bfseries\color{colorESCOM} ESCUELA SUPERIOR DE CÓMPUTO\par}\vspace{2pt}
{\small\color{colorIPN} Web Client and Backend Development Frameworks\par}
\end{minipage}\hfill
\begin{minipage}[c]{0.15\textwidth}\flushright\includegraphics[height=2cm,keepaspectratio]{ESCOM.png}\end{minipage}
\vspace{0.5cm}
{\centering{\LARGE\bfseries\color{colorESCOM} Diccionario de datos\par}\vspace{4pt}
{\large\itshape\color{colorIPN} Profesor: Dr. José Asunción Enríquez Zárate\par}
{\large\itshape\color{colorIPN} Alumnos: Vázquez Salto Kenya Marisol; Barragan Osorio Diego José Maria -- Grupo 7CM2\par}\par}
\vspace{0.4cm}
"""


def main():
    tablas, colecciones = leer_tablas(), leer_colecciones()
    assert set(tablas) == set(TABLAS), set(tablas) ^ set(TABLAS)
    assert set(colecciones) == set(COLECCIONES)
    for nombre, (columnas, _) in tablas.items():           # cada columna debe tener descripción
        faltan = [c["col"] for c in columnas if c["col"] not in TABLAS[nombre][1]]
        assert not faltan, (nombre, faltan)
    for nombre, (filas, _) in colecciones.items():
        faltan = [f["campo"] for f in filas if not f["desc"]]
        assert not faltan, (nombre, faltan)

    md = "# Diccionario de datos: AsistenteMCP\n\n" + INTRO + "\n## Diagrama entidad-relación (base relacional)\n\n" \
        + md_er(tablas) + "## Base relacional: YugabyteDB\n\n" + md_tablas(tablas) \
        + "## Base documental: MongoDB Atlas\n\n" + md_colecciones(colecciones)
    (SALIDA / "Diccionario_de_datos.md").write_text(md, encoding="utf-8")
    (SALIDA / "Diccionario_de_datos.json").write_text(
        json.dumps(a_json(tablas, colecciones), ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    intro_tex = esc(INTRO.replace("`", "")).replace("\n\n", "\\par\\medskip\n")
    with tempfile.TemporaryDirectory(prefix="diccionario_") as d:
        d = Path(d)
        for logo in ("IPN.png", "ESCOM.png"):
            shutil.copy(LOGOS / logo, d / logo)
        (d / "doc.tex").write_text(PREAMBULO + intro_tex + "\n" + tex_cuerpo(tablas, colecciones) + "\n\\end{document}\n", encoding="utf-8")
        for _ in range(2):
            r = subprocess.run(["pdflatex", "-interaction=nonstopmode", "-halt-on-error", "doc.tex"], cwd=d, capture_output=True, text=True, encoding="utf-8", errors="replace")
            if r.returncode:
                raise SystemExit(r.stdout[-2000:])
        shutil.copy(d / "doc.pdf", SALIDA / "Diccionario_de_datos.pdf")
    informe = RAIZ / "entrega" / "informe"
    if informe.is_dir():
        (informe / "anexo_diccionario.tex").write_text(tex_anexo(tablas, colecciones), encoding="utf-8")
        print("Anexo para el informe:", informe / "anexo_diccionario.tex")
    print("OK", SALIDA / "Diccionario_de_datos.md", SALIDA / "Diccionario_de_datos.pdf")
    print(sum(len(c) for c, _ in tablas.values()), "columnas;", sum(len(f) for f, _ in colecciones.values()), "campos")


main()
