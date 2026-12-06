#!/usr/bin/env python3
"""Genera la guia tecnica en PDF (docs/Guia_AsistenteMCP.pdf) con Google Chrome sin ventana.

Uso, desde BACKEND_JAVA:  python3 docs/guia/generar.py
No necesita librerias adicionales. No usa credenciales ni se conecta a las bases.
"""
import html
import shutil
import subprocess
import tempfile
from pathlib import Path

AQUI = Path(__file__).resolve().parent
HTML = AQUI / "guia.html"
PDF = AQUI.parent / "Guia_AsistenteMCP.pdf"
URL = "https://asistentemcp-dbbqepcsazc2akck.chilecentral-01.azurewebsites.net"
GUINDA = "#6b0f3a"


# ---------------------------------------------------------------- utilidades
def tabla(encabezados, filas, clase=""):
    cab = "".join(f"<th>{c}</th>" for c in encabezados)
    cuerpo = "".join("<tr>" + "".join(f"<td>{c}</td>" for c in f) + "</tr>" for f in filas)
    return f'<table class="{clase}"><thead><tr>{cab}</tr></thead><tbody>{cuerpo}</tbody></table>'


def codigo(texto):
    return f"<pre>{html.escape(texto.strip())}</pre>"


def nota(texto, tipo="nota"):
    return f'<div class="{tipo}">{texto}</div>'


def svg(ancho, alto, partes, pie):
    return (f'<figure><svg viewBox="0 0 {ancho} {alto}" xmlns="http://www.w3.org/2000/svg">'
            '<defs><marker id="f" markerWidth="9" markerHeight="9" refX="7" refY="4.5" orient="auto-start-reverse">'
            '<path d="M0,0 L9,4.5 L0,9 z" fill="#444"/></marker></defs>'
            + "".join(partes) + f"</svg><figcaption>{pie}</figcaption></figure>")


def caja(x, y, w, h, titulo, lineas=(), fondo="#fff", borde=GUINDA):
    s = [f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="6" fill="{fondo}" stroke="{borde}" stroke-width="1.4"/>']
    base = y + h / 2 - len(lineas) * 7 + 4
    s.append(f'<text x="{x + w / 2}" y="{base}" text-anchor="middle" class="t">{titulo}</text>')
    for i, linea in enumerate(lineas):
        s.append(f'<text x="{x + w / 2}" y="{base + 15 * (i + 1)}" text-anchor="middle" class="s">{linea}</text>')
    return "".join(s)


def flecha(x1, y1, x2, y2, texto="", tx=None, ty=None, punteada=False, ancla="middle"):
    trazo = ' stroke-dasharray="5 4"' if punteada else ""
    s = f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="#444" stroke-width="1.3" marker-end="url(#f)"{trazo}/>'
    if texto:
        tx = (x1 + x2) / 2 if tx is None else tx
        ty = (y1 + y2) / 2 - 5 if ty is None else ty
        s += f'<text x="{tx}" y="{ty}" text-anchor="{ancla}" class="e">{texto}</text>'
    return s


def entidad(x, y, w, nombre, campos):
    h = 22 + 13 * len(campos) + 6
    s = [f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="4" fill="#fff" stroke="{GUINDA}" stroke-width="1.2"/>',
         f'<rect x="{x}" y="{y}" width="{w}" height="21" rx="4" fill="{GUINDA}"/>',
         f'<text x="{x + w / 2}" y="{y + 15}" text-anchor="middle" class="h">{nombre}</text>']
    for i, c in enumerate(campos):
        s.append(f'<text x="{x + 7}" y="{y + 35 + 13 * i}" class="c">{c}</text>')
    return "".join(s)


def rel(puntos, uno, muchos):
    d = "M" + " L".join(f"{x},{y}" for x, y in puntos)
    return (f'<path d="{d}" fill="none" stroke="#555" stroke-width="1.1"/>'
            f'<text x="{uno[0]}" y="{uno[1]}" class="k">1</text>'
            f'<text x="{muchos[0]}" y="{muchos[1]}" class="k">N</text>')


# ---------------------------------------------------------------- diagramas
d_general = svg(760, 400, [
    '<rect x="6" y="6" width="500" height="388" rx="8" fill="#f6f6f8" stroke="#bbb" stroke-dasharray="6 4"/>',
    '<text x="16" y="26" class="z">Equipo local (Docker Compose)</text>',
    caja(30, 45, 130, 52, "Persona usuaria", ["Navegador web"]),
    caja(30, 150, 130, 62, "Frontend", ["React + nginx", "puerto 8080"]),
    caja(205, 150, 130, 62, "agent", ["Spring Boot", "5062 → 5000"]),
    caja(205, 45, 130, 52, "Ollama", ["modelo qwen3:8b"]),
    caja(360, 150, 130, 62, "mcp-server", ["13 tools + REST", "puerto 5000"], "#fbeef4"),
    caja(250, 305, 110, 55, "MySQL", ["perfil local"]),
    caja(380, 305, 110, 55, "MongoDB", ["perfil local"]),
    flecha(95, 97, 95, 148, "chat", 108, 126, ancla="start"),
    flecha(160, 181, 203, 181, "/api/"),
    flecha(270, 150, 270, 99, "HTTP 11434", 278, 128, ancla="start"),
    flecha(335, 181, 358, 181),
    '<text x="347" y="232" text-anchor="middle" class="e">MCP /mcp</text>',
    flecha(395, 212, 305, 303),
    flecha(440, 212, 440, 303),
    '<rect x="530" y="6" width="224" height="388" rx="8" fill="#eef4fb" stroke="#8aa9c9" stroke-dasharray="6 4"/>',
    '<text x="540" y="26" class="z">Nube</text>',
    caja(560, 45, 170, 66, "Azure App Service", ["mcp-server publicado", "Chile Central, F1"], "#fbeef4"),
    caja(560, 150, 170, 55, "YugabyteDB Aeon", ["base asistente_mcp"]),
    caja(560, 240, 170, 55, "MongoDB Atlas", ["base escuela"]),
    caja(560, 325, 170, 48, "Gmail SMTP", ["puerto 587"]),
    flecha(645, 111, 645, 148, "TLS", 655, 134, ancla="start"),
    '<path d="M730,80 L742,80 L742,350 L732,350" fill="none" stroke="#444" stroke-width="1.3" marker-end="url(#f)"/>',
    '<path d="M742,267 L732,267" fill="none" stroke="#444" stroke-width="1.3" marker-end="url(#f)"/>',
    flecha(490, 168, 558, 175, "perfil cloud", 522, 160, True),
    flecha(490, 198, 558, 258, punteada=True),
], "Figura 1. Vista general. El mcp-server es el mismo programa en el equipo local y en Azure; el perfil de "
   "Spring Boot decide con qué bases trabaja.")

d_flujo = svg(760, 330, [
    *[caja(x, 8, 120, 34, n) for x, n in [(8, "Frontend"), (168, "agent"), (328, "Ollama"), (488, "mcp-server"), (636, "Bases")]],
    *[f'<line x1="{x}" y1="42" x2="{x}" y2="322" stroke="#bbb" stroke-dasharray="3 4"/>' for x in (68, 228, 388, 548, 696)],
    flecha(68, 65, 226, 65, "1. POST /chat (mensaje)"),
    flecha(228, 92, 546, 92, "2. pide la lista de tools (tools/list)", 470),
    flecha(228, 124, 386, 124, "3. ¿qué tool uso?"),
    flecha(388, 150, 230, 150, "4. decisión en JSON", punteada=True),
    '<text x="236" y="176" class="e">5. valida la decisión y los argumentos</text>',
    flecha(228, 196, 546, 196, "6. ejecuta la tool (tools/call)", 470),
    flecha(548, 218, 694, 218, "7. consulta o escribe"),
    flecha(696, 240, 550, 240, "datos", punteada=True),
    flecha(548, 258, 230, 258, "8. resultado JSON", 470, punteada=True),
    flecha(228, 282, 386, 282, "9. redacta la respuesta"),
    flecha(388, 300, 230, 300, "texto", punteada=True),
    flecha(228, 318, 70, 318, "10. response + toolUsed", punteada=True),
], "Figura 2. Recorrido de un mensaje del chat.")

d_er = svg(760, 560, [
    entidad(300, 8, 160, "programas_academicos", ["id (PK)", "clave (única)", "nombre", "creditos_totales"]),
    entidad(30, 120, 160, "estudiantes", ["id (PK)", "programa_academico_id (FK)", "boleta (única)", "nombre", "correo", "telefono (único)"]),
    entidad(570, 120, 160, "materias", ["id (PK)", "programa_academico_id (FK)", "clave (única)", "nombre", "creditos", "semestre"]),
    entidad(300, 150, 160, "grupos", ["id (PK)", "clave_grupo", "periodo", "semestre"]),
    entidad(300, 300, 160, "grupos_materia", ["id (PK)", "grupo_id (FK)", "materia_id (FK)", "profesor_id (FK)", "cupo"]),
    entidad(570, 300, 160, "profesores", ["id (PK)", "numero_empleado (único)", "nombre", "correo (único)", "telefono (único)"]),
    entidad(30, 285, 160, "inscripciones", ["id (PK)", "estudiante_id (FK)", "grupo_materia_id (FK)", "fecha_inscripcion", "estado"]),
    entidad(30, 432, 160, "archivos", ["id (PK)", "estudiante_id (FK)", "nombre, tipo_mime", "tamano, contenido", "fecha_subida"]),
    entidad(300, 438, 160, "horarios", ["id (PK)", "grupo_materia_id (FK)", "salon_id (FK)", "dia", "hora_inicio, hora_fin"]),
    entidad(570, 445, 160, "salones", ["id (PK)", "numero (único)", "capacidad", "tipo"]),
    rel([(300, 45), (110, 45), (110, 120)], (288, 40), (116, 114)),
    rel([(460, 45), (650, 45), (650, 120)], (466, 40), (656, 114)),
    rel([(380, 230), (380, 300)], (386, 244), (386, 294)),
    rel([(570, 200), (520, 200), (520, 320), (460, 320)], (558, 195), (466, 315)),
    rel([(570, 350), (460, 350)], (558, 345), (466, 345)),
    rel([(110, 226), (110, 285)], (116, 240), (116, 279)),
    rel([(300, 330), (190, 330)], (288, 325), (196, 325)),
    rel([(30, 170), (10, 170), (10, 470), (30, 470)], (17, 164), (17, 464)),
    rel([(380, 393), (380, 438)], (386, 406), (386, 432)),
    rel([(570, 480), (460, 480)], (558, 475), (466, 475)),
], "Figura 3. Modelo relacional (10 tablas). 1 y N indican la cardinalidad de cada relación.")

d_hibrido = svg(760, 250, [
    '<text x="10" y="18" class="z">Relacional (MySQL / YugabyteDB)</text>',
    '<text x="480" y="18" class="z">Documental (MongoDB / Atlas)</text>',
    caja(10, 30, 190, 40, "estudiantes.id"),
    caja(10, 85, 190, 40, "grupos_materia.id"),
    caja(10, 140, 190, 40, "materias.id · grupos.id"),
    caja(10, 195, 190, 40, "profesores.id"),
    caja(480, 35, 270, 55, "historial_academico", ["1 documento por estudiante"], "#eef7ee", "#2f7d32"),
    caja(480, 108, 270, 55, "evaluaciones", ["1 por estudiante, materia, periodo e intento"], "#eef7ee", "#2f7d32"),
    caja(480, 181, 270, 55, "trayectoria_academica", ["1 documento por estudiante"], "#eef7ee", "#2f7d32"),
    flecha(478, 62, 204, 50, "estudiante_id", 330, 46, True),
    flecha(478, 130, 204, 105, "grupo_materia_id", 330, 108, True),
    flecha(478, 142, 204, 160, "materia_id, grupo_id", 330, 148, True),
    flecha(478, 208, 204, 215, "profesor_id", 330, 205, True),
], "Figura 4. Referencias lógicas entre motores. Los documentos guardan IDs numéricos de la base relacional; "
   "no existen llaves foráneas entre ambas bases.")

d_azure = svg(760, 215, [
    caja(8, 70, 150, 70, "Cliente", ["Swagger UI, curl", "o cliente MCP"]),
    '<rect x="230" y="12" width="270" height="190" rx="8" fill="#eef4fb" stroke="#8aa9c9" stroke-dasharray="6 4"/>',
    '<text x="240" y="30" class="z">Azure · rg-asistente-mcp · Chile Central</text>',
    caja(255, 45, 220, 140, "App Service «asistentemcp»", ["plan-asistente-mcp (F1, gratis)", "Linux · Java 21 · Java SE",
                                                      "app.jar (perfil cloud)", "variables de entorno", "certificado root.crt"], "#fbeef4"),
    caja(580, 14, 172, 55, "YugabyteDB Aeon", ["TLS verify-full, 5433"]),
    caja(580, 82, 172, 55, "MongoDB Atlas", ["mongodb+srv (TLS)"]),
    caja(580, 150, 172, 50, "Gmail SMTP", ["STARTTLS, 587"]),
    flecha(158, 105, 253, 105, "HTTPS", 194, 98),
    '<text x="194" y="120" text-anchor="middle" class="e">+ token</text>',
    flecha(475, 80, 578, 42), flecha(475, 110, 578, 110), flecha(475, 150, 578, 175),
], "Figura 5. Lo que está publicado en la nube.")

# ---------------------------------------------------------------- contenido
secciones = []


def seccion(titulo, cuerpo):
    secciones.append((titulo, cuerpo))


seccion("Cómo usar esta guía", f"""
<p>Esta guía está pensada para <b>quien redactará el informe</b>. Explica qué es el sistema, cómo se conectan sus
partes, qué guarda cada base, qué está publicado en la nube y cómo probarlo. Al final hay una propuesta de
estructura para el informe y una lista de capturas.</p>
{tabla(["Si necesitas escribir sobre…", "Ve a la sección"], [
    ["Objetivo y utilidad del sistema", "1"], ["Arquitectura, tecnologías y conexiones", "2 y 3"],
    ["Frontend, agent y servidor MCP", "4, 5 y 6"], ["Bases de datos, relaciones y nubes", "7, 8 y 9"],
    ["Backend publicado en Azure", "10"], ["Archivos, PDF, correo y seguridad", "11 y 12"],
    ["Pruebas de uso y resultados", "13 y 14"], ["Armar el informe y los entregables", "15 y 16"]])}
{nota("<b>Regla para el informe:</b> afirma solo lo que aparece como comprobado, con su fecha. Lo marcado como "
      "<b>pendiente</b> todavía no se ha probado.", "aviso")}
{nota("Esta guía no contiene contraseñas ni tokens. Las credenciales se entregan por separado, en el documento "
      "privado de Moodle, y nunca se suben a Git.")}
""")

seccion("1. ¿Qué es el sistema y para qué sirve?", f"""
<p><b>AsistenteMCP</b> es un chatbot académico. Permite consultar y modificar información escolar escribiendo en
lenguaje natural, por ejemplo <i>«Muéstrame el horario del estudiante con boleta 2025000003 en el periodo
2026-2»</i>. Un modelo de lenguaje interpreta la petición, elige una herramienta (<i>tool</i>) y el sistema la
ejecuta sobre las bases de datos.</p>
<p>Es una <b>prueba de concepto escolar</b>: demuestra que un agente de inteligencia artificial puede operar, de
forma controlada, sobre una base relacional y una base documental mediante el protocolo <b>MCP</b>
(<i>Model Context Protocol</i>).</p>
<h3>Qué permite hacer</h3>
{tabla(["Función", "Cómo se usa"], [
    ["Consultar estudiantes, profesores, materias y grupos", "Chat o API REST"],
    ["Consultar horario, historial, evaluaciones, expediente y carga académica", "Chat o API REST"],
    ["Registrar, actualizar y eliminar estudiantes", "Chat o API REST"],
    ["Registrar evaluaciones", "Chat o API REST"],
    ["Alta, baja y cambio de profesores, materias, grupos y programas académicos", "API REST"],
    ["Subir, listar, descargar y eliminar archivos de un estudiante", "API REST"],
    ["Generar el expediente académico en PDF y enviarlo por correo", "API REST"]])}
<h3>Alcance y límites</h3>
<ul><li>No es un sistema escolar completo: no hay usuarios, roles ni inicio de sesión; el acceso usa tokens fijos.</li>
<li>Salones, horarios, inscripciones y materias por grupo se consultan, pero no tienen alta ni baja.</li>
<li>Los datos son de prueba; el expediente PDF indica que no tiene validez oficial.</li></ul>
""")

seccion("2. Arquitectura general y tecnologías", d_general + tabla(
    ["Componente", "Responsabilidad", "¿Publicado en la nube?"], [
        ["Frontend", "Interfaz del chat", "No"],
        ["agent", "Recibe el chat, consulta al modelo, valida la decisión y llama la tool", "No"],
        ["Ollama (qwen3:8b)", "Modelo de lenguaje", "No"],
        ["mcp-server", "13 tools MCP, API REST, Swagger, PDF y correo. <b>Único que accede a las bases</b>", "<b>Sí, Azure</b>"],
        ["MySQL → YugabyteDB Aeon", "Datos estructurados y relacionados", "<b>Sí</b>"],
        ["MongoDB → MongoDB Atlas", "Historial, trayectoria y evaluaciones", "<b>Sí</b>"]]) + """
<h3>Tecnologías y versiones</h3>""" + tabla(["Parte", "Tecnología"], [
    ["Backend", "Java 21, Spring Boot 4.2.0, Apache Tomcat 11.0.27"],
    ["Servidor MCP", "Spring AI 2.1.0, SDK MCP 2.2.0"],
    ["Acceso a datos", "Spring Data JPA 4.2.0 / Hibernate 7.4.15; Spring Data MongoDB 5.2.0"],
    ["Seguridad y documentación", "Spring Security 7.2.0; springdoc 3.1.1 (Swagger UI 5.32.14)"],
    ["PDF y correo", "OpenPDF 2.0.3; Spring Mail con Gmail SMTP"],
    ["Frontend", "React 19, Vite 7, nginx"],
    ["Bases", "MySQL 8.0 y MongoDB 8.2 (local); YugabyteDB Aeon y MongoDB Atlas 8.0 (nube)"],
    ["Ejecución", "Docker y Docker Compose; Azure App Service"]]))

seccion("3. Cómo se conectan las partes", tabla(["De → a", "Protocolo", "Protección"], [
    ["Navegador → Frontend", "HTTP, puerto 8080", "Uso local"],
    ["Frontend → agent", "REST/JSON. nginx reenvía <code>/api/</code> al agent", "<code>API_AUTH_TOKEN</code>"],
    ["Frontend → mcp-server (Reportes)", "REST. nginx reenvía solo <code>reporte</code> y <code>enviarExpediente</code>", "<code>API_AUTH_TOKEN</code>"],
    ["agent → Ollama", "HTTP, puerto 11434 (espera máxima 100 s)", "Red interna de Docker"],
    ["agent → mcp-server", "MCP <i>Streamable HTTP</i> sin estado en <code>/mcp</code> (mensajes JSON-RPC)", "<code>MCP_AUTH_TOKEN</code>"],
    ["Cliente → API REST / Swagger", "REST/JSON; HTTPS en Azure", "<code>API_AUTH_TOKEN</code>"],
    ["mcp-server → relacional", "JDBC: MySQL (local) o PostgreSQL/YSQL (YugabyteDB)", "Usuario <code>mcp_user</code>; TLS en la nube"],
    ["mcp-server → documental", "Protocolo MongoDB; <code>mongodb+srv</code> en Atlas", "Usuario <code>mcp_user</code>; TLS en la nube"],
    ["mcp-server → Gmail", "SMTP, puerto 587", "Contraseña de aplicación"]]) + d_flujo + """
<h3>Ejemplo del contrato del chat</h3>""" + codigo('''
POST /chat
Authorization: Bearer <API_AUTH_TOKEN>
{ "message": "Consulta al estudiante con boleta 2025000003" }

Forma de la respuesta (el texto lo redacta el modelo y puede variar):
{ "response": "<texto para la persona usuaria>", "toolUsed": "consultar_estudiante" }
''') + """
<h3>Perfiles de configuración</h3>""" + tabla(["", "<code>local</code> (predeterminado)", "<code>cloud</code>"], [
    ["Relacional", "MySQL, puerto 3307", "YugabyteDB Aeon, base <code>asistente_mcp</code>"],
    ["Documental", "MongoDB, puerto 27017", "MongoDB Atlas, base <code>escuela</code>"],
    ["Activación", "No requiere nada", "<code>SPRING_PROFILES_ACTIVE=cloud</code>"],
    ["Conexiones", "10 (predeterminado de Spring)", "Máximo 5"]]) +
    "<p>Las dos parejas de bases <b>no se sincronizan</b>: lo que se guarda en una no aparece en la otra.</p>")

seccion("4. Frontend", """
<p>Aplicación web en React que funciona como ventana de chat. En Docker la sirve nginx en
<code>http://localhost:8080</code>.</p>
""" + tabla(["Elemento", "Qué hace"], [
    ["Pantalla de acceso", "Pide el token de la API y lo comprueba con <code>GET /chat/acceso</code>"],
    ["Chat", "Envía el mensaje a <code>POST /chat</code> y muestra la respuesta y la tool usada"],
    ["Panel de herramientas", "Muestra las 13 tools, su origen de datos y el tipo de operación"],
    ["Ejemplos", "Frases listas para probar (consulta, expediente, evaluaciones y horario)"],
    ["Reportes", "Con una boleta: descargar el expediente en PDF o enviarlo por correo, con confirmación"]]) + """
<p>El frontend <b>no accede a las bases</b>. El chat habla con el <code>agent</code>. La pantalla <b>Reportes</b>
no usa el modelo: nginx reenvía al <code>mcp-server</code> solo la descarga del expediente y su envío por correo, con el
mismo token.</p>
<figure><img src="img/reportes.png" class="captura"><figcaption>Pantalla Reportes (prueba local con datos
desechables y un servidor de correo falso).</figcaption></figure>""" +
    nota("El panel de herramientas del frontend rotula el origen como «MySQL»; en el perfil <code>cloud</code> "
         "esos datos están en YugabyteDB."))

seccion("5. El agent", """
<p>Servicio Spring Boot que orquesta la conversación:</p>
<ol><li>Obtiene del <code>mcp-server</code> la lista de tools y sus esquemas.</li>
<li>Pide al modelo una decisión en un formato JSON fijo: si necesita una tool, cuál y con qué argumentos.</li>
<li><b>Valida la decisión</b>: la tool debe existir y los argumentos deben cumplir su esquema.</li>
<li>Ejecuta <b>una sola tool</b> por mensaje (no encadena).</li>
<li>Pide al modelo que redacte la respuesta usando únicamente el resultado obtenido.</li></ol>
<h3>Protecciones</h3>
<ul><li><b>No se aceptan identificadores inventados:</b> la boleta en las escrituras, los ID de
<code>registrar_evaluacion</code>, el <code>estudianteId</code> de historial y evaluaciones y el año del periodo deben
aparecer escritos en el mensaje. Con el modelo real, ante «Elimina a un estudiante» el modelo inventó una boleta y
esta regla la bloqueó.</li>
<li>Si faltan datos, pregunta y pide reenviar la solicitud completa.</li>
<li>Si falla un servicio o se agota el tiempo, responde con un mensaje controlado, sin detalles internos.</li></ul>
""" + tabla(["Endpoint del agent", "Uso"], [
    ["<code>POST /chat</code>", "Conversación"], ["<code>GET /chat/acceso</code>", "Comprobar el token"],
    ["<code>GET /test/mcp/tools</code>", "Diagnóstico: lista de tools"]]))

seccion("6. El servidor MCP (mcp-server)", """
<p><b>MCP</b> es un protocolo estándar para que un modelo de lenguaje use herramientas externas. Cada <i>tool</i>
tiene un nombre, una descripción y un esquema JSON de sus argumentos. El mismo servidor ofrece además una API REST.</p>
""" + tabla(["Tool", "Argumentos obligatorios", "Tipo", "Datos"], [
    ["consultar_estudiante", "boleta", "Consulta", "Relacional"],
    ["consultar_historial", "estudianteId", "Consulta", "MongoDB"],
    ["consultar_expediente", "boleta", "Consulta", "Ambas"],
    ["consultar_profesor", "numeroEmpleado", "Consulta", "Relacional"],
    ["consultar_materia", "clave", "Consulta", "Relacional"],
    ["consultar_grupo", "claveGrupo, periodo", "Consulta", "Relacional"],
    ["consultar_horario_estudiante", "boleta, periodo", "Consulta", "Relacional"],
    ["consultar_evaluaciones", "estudianteId, periodo", "Consulta", "MongoDB"],
    ["consultar_carga_academica", "boleta, periodo", "Consulta", "Ambas"],
    ["registrar_estudiante", "boleta, nombre, correo, telefono, programaAcademico", "Escritura", "Relacional"],
    ["actualizar_estudiante", "boleta (y los campos a cambiar)", "Escritura", "Relacional"],
    ["eliminar_estudiante", "boleta", "Escritura", "Relacional"],
    ["registrar_evaluacion", "estudianteId, grupoMateriaId, materiaId, grupoId, profesorId, periodo, intento, evaluaciones", "Escritura", "MongoDB"]],
    "compacta") + """
<h3>Arquitectura por capas</h3>""" + codigo('''
tool (MCP)  ─┐
             ├─> service ──> dao (JpaRepository / MongoRepository) ──> bases de datos
controller ──┘     reglas de negocio, transacciones y conversión entre entity/document y dto
''') + tabla(["Paquete", "Contenido"], [
    ["<code>entity</code> / <code>document</code>", "Entidades JPA / documentos MongoDB"],
    ["<code>dao</code>", "Acceso a datos"], ["<code>dto</code>", "Datos de entrada (validados) y de salida"],
    ["<code>service</code>", "Reglas de negocio"], ["<code>controller</code> / <code>tool</code>", "API REST / tools MCP"],
    ["<code>config</code> / <code>exception</code>", "Seguridad, MCP, OpenAPI / manejo de errores"]]) + """
<h3>API REST: 38 operaciones</h3>""" + tabla(["Grupo", "Operaciones"], [
    ["Catálogos: profesores, materias, grupos y programas académicos", "Listar, consultar, crear, actualizar y eliminar"],
    ["Estudiantes", "<code>GET /estudiantes</code>, <code>GET /estudiantes/{boleta}</code>, registrar, actualizar y eliminar"],
    ["Consultas académicas", "<code>/historial/{estudianteId}</code>, <code>/expedientes/{boleta}</code>, <code>/horarios/{boleta}</code>, <code>/cargaAcademica/{boleta}</code>"],
    ["Evaluaciones", "<code>GET /evaluaciones/{estudianteId}</code>, <code>POST /evaluaciones/registrarEvaluacion</code>"],
    ["Archivos, PDF y correo", "<code>/estudiantes/{boleta}/archivos</code>, <code>/reporte</code>, <code>/reporte/guardar</code>, <code>/enviarExpediente</code>"]]))

seccion("7. Base de datos relacional y YugabyteDB", """
<p>Guarda el <b>estado actual</b> de la escuela: quién es quién, qué se ofrece, cuándo y dónde, quién está inscrito y
los archivos. Conviene un modelo relacional porque los datos son estructurados, están muy relacionados y deben
cumplir reglas de integridad.</p>""" + d_er + tabla(["Tabla", "Qué guarda", "Registros migrados"], [
    ["programas_academicos", "Carreras: clave, nombre y créditos", "3"],
    ["estudiantes", "Boleta, nombre, correo, teléfono y programa", "10,001"],
    ["materias", "Clave, nombre, créditos, semestre y programa", "162"],
    ["profesores", "Número de empleado, nombre, correo y teléfono", "180"],
    ["salones", "Número, capacidad y tipo (aula o laboratorio)", "70"],
    ["grupos", "Clave de grupo, periodo y semestre", "907"],
    ["grupos_materia", "Materia ofertada en un grupo, con profesor y cupo (tabla central)", "5,832"],
    ["horarios", "Día, hora de inicio y fin, y salón de cada oferta", "10,367"],
    ["inscripciones", "Estudiante inscrito en una oferta; estado ACTIVA o INACTIVA", "173,887"],
    ["archivos", "PDF, JPG o PNG de un estudiante (contenido binario)", "0"],
    ["<b>Total</b>", "", "<b>201,409</b>"]]) + """
<h3>Relaciones principales</h3>
<ul><li>Un programa académico tiene muchos estudiantes y muchas materias (1:N).</li>
<li>Grupos y materias se relacionan N:M mediante <code>grupos_materia</code>, que además asigna el profesor.</li>
<li>Estudiantes y ofertas se relacionan N:M mediante <code>inscripciones</code>.</li>
<li>Una oferta tiene uno o varios horarios; cada horario usa un salón.</li>
<li>Un estudiante puede tener cero o varios archivos.</li></ul>
<h3>Reglas de integridad</h3>
<ul><li>Llaves foráneas con <code>ON DELETE RESTRICT</code> y <code>ON UPDATE CASCADE</code>.</li>
<li>Únicos: boleta, teléfono del estudiante, claves, número de empleado, número de salón; (clave de grupo, periodo);
(grupo, materia); (estudiante, oferta).</li>
<li>Cada bloque de horario dura al menos 90 minutos; los días van de lunes a viernes.</li>
<li>No se puede eliminar un estudiante con inscripciones o archivos (respuesta 409).</li></ul>
<h3>La nube: YugabyteDB Aeon</h3>
<p>YugabyteDB es una base SQL distribuida compatible con PostgreSQL. Se usa su servicio administrado (Aeon), plan
gratuito.</p>""" + tabla(["Aspecto", "Configuración"], [
    ["Base", "<code>asistente_mcp</code>, con colocación (<i>colocation</i>)"],
    ["Versión", "PostgreSQL 15.12 / YB 2026.1.3.1"], ["Puerto y cifrado", "5433, TLS con <code>sslmode=verify-full</code>"],
    ["Usuario de la aplicación", "<code>mcp_user</code>, sin privilegios de administración y con permisos por tabla"],
    ["Acceso de red", "Lista de direcciones IP permitidas (incluye las de salida de Azure)"],
    ["Migración (2026-12-02)", "201,409 registros con sus ID originales, en una transacción; 158 revisiones, 0 fallas"],
    ["Diferencia intencional", "Nombre y correo sintéticos originales de un estudiante"]]) + """
<h3>Cambios al pasar de MySQL a YugabyteDB</h3>""" + tabla(["MySQL", "YugabyteDB"], [
    ["<code>INT AUTO_INCREMENT</code>", "<code>INTEGER GENERATED BY DEFAULT AS IDENTITY</code> (los ID nuevos pueden tener saltos)"],
    ["<code>LONGBLOB</code> / <code>DATETIME</code>", "<code>BYTEA</code> / <code>TIMESTAMP(0)</code>"],
    ["<code>ENUM</code>", "Tipo <code>dia_semana</code>; <code>VARCHAR</code> con <code>CHECK</code> para el estado"],
    ["Ignora mayúsculas y acentos", "Los distingue; funciones propias compensan los casos necesarios"]]) +
    nota("Plan gratuito: pocas conexiones simultáneas, sin respaldos, el clúster se pausa tras 10 días sin actividad "
         "y se elimina a los 15.", "aviso"))

seccion("8. Base de datos no relacional y MongoDB Atlas", """
<p>MongoDB guarda la <b>información histórica y flexible</b> en documentos con listas anidadas: cada estudiante tiene
un número distinto de periodos, eventos y evaluaciones, y cada evaluación puede tener detalles o entregables
diferentes.</p>""" + tabla(["Colección", "Qué guarda", "Documentos", "Índices", "Uso en la aplicación"], [
    ["evaluaciones", "Componentes de evaluación de un estudiante en una materia", "161,383", "7", "Consulta y registro"],
    ["historial_academico", "Resultados por periodo: calificación, estado, tipo de curso, intento", "8,319", "6", "Consulta"],
    ["trayectoria_academica", "Eventos: inscripción, baja, cambio de grupo, aprobación, recursamiento…", "10,000", "6", "No (se migró con los datos)"],
    ["<b>Total</b>", "", "<b>179,702</b>", "<b>19</b>", ""]], "compacta") + """
<h3>Ejemplo de documento en <code>evaluaciones</code> (ilustrativo, con datos ficticios)</h3>""" + codigo('''
{
  "estudiante_id": 3, "grupo_materia_id": 25, "materia_id": 11, "grupo_id": 5, "profesor_id": 43,
  "periodo": "2026-2", "intento": 1,
  "evaluaciones": [
    { "tipo": "PARCIAL", "nombre": "Primer parcial", "calificacion": 8.5, "ponderacion": 30,
      "fecha": ISODate("2026-09-01T00:00:00Z"),
      "detalles": { "...": "libre según la evaluación" },
      "entregables": [ { "nombre": "Reporte", "tipo": "PDF" } ] }
  ],
  "calificacion_final": 8.5,
  "fecha_creacion": ISODate("..."), "fecha_actualizacion": ISODate("...")
}
''') + """
<h3>Estructura de las otras colecciones</h3>""" + codigo('''
historial_academico:   estudiante_id, periodos[ periodo, semestre, materias[ grupo_materia_id, materia_id,
                       grupo_id, profesor_id, calificacion, estado, tipo_curso, intento, fecha_cierre ] ]
trayectoria_academica: estudiante_id, eventos[ tipo, fecha, periodo, materia_id, grupo_id, motivo, ... ]
''') + """
<h3>Reglas de la base documental</h3>
<ul><li>Cada colección tiene un validador <code>$jsonSchema</code> en modo estricto.</li>
<li>Tipos de evaluación: PARCIAL, PROYECTO, PRACTICA, LABORATORIO, EXPOSICION, TAREA, EXAMEN_FINAL y OTRO.
Calificaciones de 0 a 10; ponderación de 0 a 100.</li>
<li>Índice único en evaluaciones: estudiante, materia, periodo e intento (un duplicado se rechaza).</li>
<li>Un solo documento de historial y de trayectoria por estudiante.</li></ul>
<h3>La nube: MongoDB Atlas</h3>""" + tabla(["Aspecto", "Configuración"], [
    ["Clúster y base", "Plan gratuito M0 (512 MB), MongoDB 8.0, base <code>escuela</code>"],
    ["Conexión", "<code>mongodb+srv</code> con TLS"],
    ["Usuario de la aplicación", "<code>mcp_user</code>: lectura en <code>escuela</code> y solo inserción en <code>evaluaciones</code>"],
    ["Acceso de red", "Lista de direcciones IP permitidas"],
    ["Migración (2026-12-03)", "179,702 documentos idénticos byte por byte; 3 validadores y 19 índices idénticos"],
    ["Espacio usado al migrar", "223.09 MiB entre datos e índices"]]))

seccion("9. Cómo se relacionan las dos bases", d_hibrido + """
<ul><li>La base relacional es la fuente de la identidad: MongoDB guarda los <b>ID numéricos</b>, no copias de nombres.</li>
<li>La <b>boleta</b> identifica al estudiante ante las personas; el <b>ID interno</b> lo relaciona entre bases. No son lo
mismo.</li>
<li>Al migrar a la nube se verificó que no faltara ningún registro relacional referido desde MongoDB.</li></ul>
<h3>Consultas híbridas</h3>""" + tabla(["Operación", "Relacional", "MongoDB"], [
    ["<code>consultar_expediente</code>", "Datos del estudiante", "Historial académico"],
    ["<code>consultar_carga_academica</code>", "Inscripciones del periodo", "Evaluaciones del periodo"],
    ["Expediente PDF", "Estudiante, materias, grupos y profesores", "Historial y evaluaciones"]]) +
    nota("<b>Limitaciones:</b> no hay integridad referencial entre motores. Registrar una evaluación no consulta la "
         "base relacional para comprobar los ID, y eliminar un estudiante no borra sus documentos de MongoDB.", "aviso"))

seccion("10. Backend en la nube: Azure App Service", f"""
<p>Desde el <b>5 de diciembre de 2026</b> el <code>mcp-server</code> está publicado en Microsoft Azure
(suscripción Azure for Students, plan gratuito). El frontend, el agent y Ollama <b>no</b> se publican: la entrega
contempla publicar solo el backend de datos.</p>
{d_azure}
{tabla(["Dato", "Valor"], [
    ["URL pública", f'<a href="{URL}/swagger-ui/index.html">{URL}</a>'],
    ["Swagger UI", "<code>/swagger-ui/index.html</code> (la raíz del dominio no es una pantalla de la aplicación)"],
    ["Aplicación / grupo / plan", "<code>asistentemcp</code> / <code>rg-asistente-mcp</code> / <code>plan-asistente-mcp</code>"],
    ["Región", "Chile Central"], ["SKU", "F1 (gratuito), 1 GB de memoria"],
    ["Entorno", "Linux, Java 21, Java SE (servidor web incluido), un solo JAR"],
    ["Seguridad", "HTTPS obligatorio (HTTP redirige con 301) y tokens Bearer nuevos, distintos de los locales"],
    ["Puerto interno", "80 (en local es 5000)"], ["Arranque observado", "Spring Boot inició en unos 20 s"]])}
<h3>Variables de entorno (solo nombres)</h3>
<p><code>SPRING_PROFILES_ACTIVE</code>, <code>JAVA_OPTS</code>, <code>WEBSITES_CONTAINER_START_TIME_LIMIT</code>,
<code>SERVER_FORWARD_HEADERS_STRATEGY</code>, <code>JPA_SHOW_SQL</code>, <code>YB_HOST</code>, <code>YB_USER</code>,
<code>YB_PASSWORD</code>, <code>YB_SSLROOTCERT</code>, <code>ATLAS_HOST</code>, <code>ATLAS_USER</code>,
<code>ATLAS_PASSWORD</code>, <code>GMAIL_USER</code>, <code>GMAIL_APP_PASSWORD</code>, <code>API_AUTH_TOKEN</code>,
<code>MCP_AUTH_TOKEN</code>.</p>
<h3>Pasos del despliegue</h3>
<ol><li>Compilar el JAR y preparar variables y certificado.</li>
<li>Crear en el portal la Web App con plan F1.</li>
<li>Iniciar sesión con Azure CLI (ejecutada en un contenedor).</li>
<li>Comprobar HTTPS obligatorio y activar los registros.</li>
<li>Permitir en YugabyteDB y Atlas las 31 direcciones IP de salida posibles de Azure.</li>
<li>Cargar variables, certificado <code>root.crt</code> y el JAR.</li>
<li>Revisar el registro de arranque y ejecutar las pruebas públicas de lectura.</li></ol>
<h3>Problemas encontrados (útiles para el informe)</h3>
{tabla(["Problema", "Solución"], [
    ["East US rechazada por la directiva de regiones de la suscripción", "Consultar en <i>Directiva → Tareas</i> las regiones permitidas"],
    ["North Central US con cuota 0 de instancias F1", "Cambiar a Chile Central, sin contratar un plan de pago"],
    ["El seguimiento de la carga del certificado se quedó en «Starting the site»", "El archivo sí se había copiado; aún no había JAR. Se continuó con el JAR"]])}
<h3>Límites del plan F1</h3>
<p>60 minutos de CPU al día, sin <i>Always On</i> (la primera petición tras un rato sin uso tarda más) y ancho de banda
reducido. La región está lejos de México, lo que puede añadir latencia; no se midió por separado.</p>
""")

seccion("11. Archivos, expediente PDF y correo", """
<h3>Archivos de estudiantes</h3>
<p>PDF, JPG o PNG de hasta 10 MB, guardados <b>dentro de la base relacional</b> (tabla <code>archivos</code>). Un
estudiante puede tener cero o varios; nunca se crean solos.</p>
<h3>Expediente académico en PDF</h3>
<p>Reúne datos del estudiante, resumen, historial por periodo y materias en curso con sus evaluaciones. El promedio
es informativo. Descargarlo no guarda nada; existe una operación aparte para guardarlo.</p>
<figure><img src="img/expediente.png" class="pagina"><figcaption>Figura 6. Primera página de un expediente generado
por la aplicación publicada en Azure (datos de prueba).</figcaption></figure>
<h3>Correo (Gmail SMTP)</h3>
<ul><li><code>POST /estudiantes/{boleta}/enviarExpediente</code> envía el PDF adjunto al correo registrado, sin guardarlo.</li>
<li>Tras un alta por REST se envía un correo de bienvenida; el alta por la tool MCP no envía nada.</li>
<li>No se envía a las direcciones <code>@alumno.mx</code> de los datos de ejemplo.</li></ul>
""" + nota("Se comprobó un envío real desde el equipo local contra la nube (2026-12-03). El 2026-12-05 se envió un correo desde Azure: Gmail SMTP lo aceptó "
           "desde el plan F1 (falta confirmar su recepción).", "aviso"))

seccion("12. Seguridad", tabla(["Medida", "Detalle"], [
    ["Dos tokens distintos", "<code>API_AUTH_TOKEN</code> para REST y chat; <code>MCP_AUTH_TOKEN</code> solo para <code>/mcp</code>"],
    ["Respuestas", "401 sin token o inválido; 403 si se usa el token del otro servicio"],
    ["Cifrado", "HTTPS en Azure; TLS hacia ambas bases"],
    ["Mínimo privilegio", "La aplicación no usa los administradores de las bases"],
    ["Red", "Las bases solo aceptan direcciones IP permitidas"],
    ["Secretos", "Fuera del repositorio; en Azure, como variables de entorno"],
    ["Errores", "Sin SQL, trazas ni datos de conexión en las respuestas"]]) +
    "<p><b>Limitaciones:</b> los tokens son fijos (sin usuarios, roles ni caducidad) y <code>API_AUTH_TOKEN</code> "
    "permite todas las operaciones REST. Swagger es visible sin token, pero no ejecuta operaciones sin él. Al terminar "
    "la evaluación deben retirarse los permisos de escritura y cambiarse el token.</p>")

seccion("13. Pruebas de uso", f"""
<h3>A. Probar la API publicada con Swagger</h3>
<ol><li>Abrir <a href="{URL}/swagger-ui/index.html">{URL}/swagger-ui/index.html</a>.</li>
<li>Pulsar <b>Authorize</b> y pegar el <code>API_AUTH_TOKEN</code> de Azure (se entrega en privado).</li>
<li>Abrir una operación, pulsar <b>Try it out</b>, llenar los datos y <b>Execute</b>.</li></ol>
<figure><img src="img/swagger.png" class="captura"><figcaption>Figura 7. Swagger UI publicado en Azure.</figcaption></figure>
<h3>B. Consultas de ejemplo (respuestas reales de Azure, 2026-12-05, datos de prueba)</h3>
{codigo('''
GET /programas-academicos
{"content":[{"id":1,"clave":"ISC","nombre":"Ingeniería en Sistemas Computacionales","creditosTotales":430},
            {"id":2,"clave":"IIA","nombre":"Ingeniería en Inteligencia Artificial","creditosTotales":432},
            {"id":3,"clave":"LCD","nombre":"Licenciatura en Ciencia de Datos","creditosTotales":432}],
 "page":{"size":20,"number":0,"totalElements":3,"totalPages":1}}

GET /estudiantes/2025000003
{"id":3,"boleta":"2025000003","nombre":"Sofía Ramírez Torres","correo":"sofia.ramirez@alumno.mx",
 "telefono":"5510000003","programaAcademico":"Ingeniería en Sistemas Computacionales"}

GET /estudiantes/9999999999                                              (404)
{"title":"Not Found","status":404,"detail":"No existe un estudiante con la boleta 9999999999",
 "codigo":"NO_ENCONTRADO"}
''')}
{tabla(["Otra consulta", "Qué muestra"], [
    ["<code>GET /historial/3</code>", "Periodos y calificaciones (MongoDB)"],
    ["<code>GET /horarios/2025000003?periodo=2026-2</code>", "Materias, profesor, día, hora y salón"],
    ["<code>GET /expedientes/2025000003</code>", "Estudiante e historial (consulta híbrida)"],
    ["<code>GET /estudiantes/2025000003/reporte</code>", "Descarga el expediente en PDF"]])}
<h3>C. Con curl</h3>
{codigo(f'''
curl -H "Authorization: Bearer $API_AUTH_TOKEN" "{URL}/estudiantes?pagina=0&tamano=5"

curl -H "Authorization: Bearer $MCP_AUTH_TOKEN" -H "Content-Type: application/json" \\
     -H "Accept: application/json, text/event-stream" \\
     -d '{{"jsonrpc":"2.0","id":1,"method":"tools/list","params":{{}}}}' "{URL}/mcp"
''')}
<h3>D. En el chat (sistema completo en el equipo local)</h3>
{tabla(["Frase", "Tool esperada"], [
    ["Consulta al estudiante con boleta 2025000003", "consultar_estudiante"],
    ["Muéstrame el expediente completo del estudiante con boleta 2025000003", "consultar_expediente"],
    ["¿Qué evaluaciones tiene el estudiante 3 en el periodo 2026-2?", "consultar_evaluaciones"],
    ["Muéstrame el horario del estudiante con boleta 2025000003 en el periodo 2026-2", "consultar_horario_estudiante"],
    ["Consulta las evaluaciones detalladas del estudiante con ID interno 3", "Ninguna: falta el periodo"]])}
<p>El modelo no siempre decide igual; conviene capturar la respuesta real obtenida.</p>
<p>Para el PDF sin Swagger: en el frontend local, menú <b>Reportes</b>, escribir la boleta y elegir
<b>Descargar PDF</b> o <b>Enviar por correo</b>.</p>
<h3>E. Ciclo de escritura con un registro de prueba</h3>
{codigo('''
1) POST   /estudiantes/registrarEstudiante
   {"boleta":"PRUEBA2026001","nombre":"Estudiante De Prueba","correo":"prueba@alumno.mx",
    "telefono":"5599990001","programaAcademico":"ISC"}
2) PATCH  /estudiantes/actualizarEstudiante/PRUEBA2026001    {"correo":"<dirección de destino>"}
3) POST   /estudiantes/PRUEBA2026001/enviarExpediente        (una sola vez: envía un correo real)
4) POST   /estudiantes/PRUEBA2026001/archivos                (campo "archivo", un PDF, JPG o PNG)
5) GET    /estudiantes/PRUEBA2026001/archivos  ->  descargar  ->  DELETE .../archivos/{id}
6) DELETE /estudiantes/eliminarEstudiante/PRUEBA2026001
''')}
{nota("Este ciclo se probó contra la nube desde el equipo local el 2026-12-03 y desde la URL de Azure el 2026-12-05 (16/16, con <code>scripts/azure/probar_escritura.py</code>). Escribe en datos reales de la nube: usa solo registros de prueba y elimínalos al terminar.", "aviso")}
""")

seccion("14. Resultados de las pruebas", tabla(["Fecha", "Prueba", "Resultado"], [
    ["2026-12-03", "<code>mcp-server</code>, perfil local (bases temporales)", "107/107"],
    ["2026-12-03", "<code>mcp-server</code>, perfil cloud (bases temporales)", "107/107"],
    ["2026-12-03", "<code>agent</code>", "30/30"],
    ["2026-12-03", "Prueba funcional por perfil: tokens, 13 tools, archivos, PDF y correo simulado", "49/49"],
    ["2026-12-03", "Frontend → agent → mcp-server en Docker, con modelo simulado", "14/14 HTTP, 6/6 Chrome"],
    ["2026-12-03", "Contra la nube con escrituras controladas (servidor en el equipo local)", "127/127"],
    ["2026-12-03", "Swagger contra la nube, operaciones GET", "16/16"],
    ["2026-12-03", "Correo real por Gmail con el PDF (aceptado por el servidor)", "1 envío"],
    ["2026-12-05", "<b>URL pública de Azure, solo lectura</b>", "<b>16/16, sin fallas</b>"],
    ["2026-12-05", "<b>URL pública de Azure, escritura</b>: alta, cambio, archivos, PDF guardado, baja y <b>1 correo</b> (Gmail lo aceptó)", "<b>16/16, sin fallas</b>"],
    ["2026-12-05", "Pantalla Reportes en Chrome (bases temporales y correo falso)", "15/15"]]) + """
<h3>Qué comprobó la prueba pública del 2026-12-05</h3>
<p>Especificación OpenAPI y Swagger; URL <code>https</code>; redirección desde HTTP; rechazo sin token, con token
incorrecto y con tokens cruzados; listados de estudiantes (10,001), profesores (180), materias (162), grupos (907) y
programas (3); lista de 13 tools; y generación de un PDF.</p>
<h3>Pendiente</h3>
<ul><li>Confirmar la recepción del correo enviado desde Azure y tomar la captura.</li>
<li>Las 13 consultas con el modelo real y el tiempo de espera real de Ollama.</li>
<li>Conectar un <code>agent</code> local al servidor publicado (no se ha probado).</li></ul>""")

seccion("15. Ejecutar el sistema completo en un equipo", codigo('''
git clone https://github.com/KenyaVaz2/AsistenteMCP.git
cd AsistenteMCP
cp proyectoBackend/poc-mpc/.env.example proyectoBackend/poc-mpc/.env
cp BACKEND_JAVA/mcp-server/secretos.properties.example BACKEND_JAVA/mcp-server/secretos.properties
# llenar los valores; generar dos tokens distintos con: openssl rand -hex 32
cd BACKEND_JAVA
docker compose --env-file ../proyectoBackend/poc-mpc/.env \\
  --env-file mcp-server/secretos.properties up -d --build
docker exec mcp-ollama ollama pull qwen3:8b        # solo la primera vez
''') + """
<ul><li>Frontend: <code>http://localhost:8080</code>. Chat directo: <code>POST http://localhost:5062/chat</code>.</li>
<li>En una instalación nueva crear la tabla <code>archivos</code> con <code>scripts/crear_tabla_archivos.sql</code>.</li>
<li>La configuración pide una GPU NVIDIA para Ollama; sin ella, quitar localmente el bloque <code>deploy</code>.</li>
<li><b>No usar <code>docker compose down -v</code></b>: borra las bases.</li></ul>""")

casillas = lambda l: '<ul class="casillas">' + "".join(f"<li>{x}</li>" for x in l) + "</ul>"
seccion("16. Guía para redactar el informe", """
<h3>Estructura sugerida</h3>""" + tabla(["Apartado del informe", "Apóyate en"], [
    ["Introducción, problema y objetivos", "Sección 1 y <code>proyectoBackend/poc-mpc/docs/sistema.md</code>"],
    ["Arquitectura desplegada", "Figuras 1, 2 y 5; secciones 2, 3 y 10"],
    ["Diseño de bases de datos", "Figuras 3 y 4; secciones 7 a 9 y <code>docs/db.md</code>"],
    ["Backend, MCP, agent y frontend", "Secciones 4 a 6"],
    ["Seguridad", "Sección 12"], ["Pruebas y evidencias", "Secciones 13 y 14"],
    ["Limitaciones, trabajo futuro y conclusiones", "Límites de las secciones 1, 9, 10, 12 y pendientes de la 14"]]) + """
<h3>Capturas que conviene incluir</h3>""" + casillas([
    "Azure, <i>Información general</i>: URL, plan F1, Linux y región",
    "Azure, <i>Configuración</i>: Java 21 y «Solo HTTPS» activado",
    "Azure, variables de entorno: solo nombres, con valores ocultos",
    "Registro de arranque: perfil <code>cloud</code> y puerto 80",
    "Listas de IP permitidas en YugabyteDB y en Atlas",
    "Tablas y conteos en YugabyteDB; colecciones y conteos en Atlas",
    "Swagger público: respuesta 401 sin autorizar y 200 autorizado",
    "Chat en el navegador con una consulta y su respuesta",
    "Pantalla Reportes con un envío confirmado",
    "Expediente PDF descargado",
    "Correo recibido con el PDF (enviado desde Azure el 2026-12-05)",
    "Subida y descarga de un archivo (en Swagger, contra Azure)"]) + """
<h3>Entregables de Moodle</h3>""" + casillas([
    "Informe en PDF: arquitectura desplegada, diagrama de base de datos y evidencias de correo, archivos y Swagger",
    "Script SQL actualizado (DDL y DML): <code>init_yugabyte.sql</code> y <code>seed_yugabyte.sql</code> (este último no está en GitHub)",
    "Enlace al código fuente (si es privado, dar acceso al docente)",
    "Documento privado con las credenciales de la base en la nube",
    "URL del API desplegada y credencial de prueba (es un token, no usuario y contraseña; confirmar con el docente)"]) +
    nota("Antes de entregar cada captura revisa que no aparezcan contraseñas, tokens, la cabecera "
         "<code>Authorization</code>, cadenas de conexión ni correos personales.", "aviso") + """
<h3>Glosario</h3>""" + tabla(["Término", "Significado"], [
    ["API REST", "Interfaz HTTP para consultar y modificar recursos"],
    ["MCP / tool", "Protocolo para que un modelo use herramientas / cada herramienta"],
    ["LLM", "Modelo de lenguaje (aquí, qwen3:8b en Ollama)"],
    ["DTO / DAO", "Objeto de transferencia de datos / objeto de acceso a datos"],
    ["Bearer token", "Clave que se envía en la cabecera <code>Authorization</code>"],
    ["App Service", "Servicio de Azure para publicar aplicaciones web sin administrar servidores"]]))

# ---------------------------------------------------------------- documento
ESTILO = f"""
@page {{ size: letter; margin: 18mm 16mm 18mm 16mm;
  @bottom-left {{ content: "AsistenteMCP · Guía técnica"; font: 8pt Arial; color: #777; }}
  @bottom-right {{ content: "Página " counter(page) " de " counter(pages); font: 8pt Arial; color: #777; }} }}
@page :first {{ @bottom-left {{ content: ""; }} @bottom-right {{ content: ""; }} }}
* {{ box-sizing: border-box; }}
body {{ font-family: Arial, "Liberation Sans", sans-serif; font-size: 10pt; line-height: 1.42; color: #1d1d1f; margin: 0; }}
h2 {{ color: {GUINDA}; font-size: 15pt; border-bottom: 2px solid {GUINDA}; padding-bottom: 3px; margin: 20px 0 10px; break-after: avoid; }}
h3 {{ color: {GUINDA}; font-size: 11pt; margin: 13px 0 6px; break-after: avoid; }}
p {{ margin: 6px 0; }} ul, ol {{ margin: 6px 0; padding-left: 20px; }} li {{ margin: 2px 0; }}
table {{ width: 100%; border-collapse: collapse; margin: 8px 0; font-size: 9pt; }}
th {{ background: {GUINDA}; color: #fff; text-align: left; padding: 4px 6px; }}
td {{ border: 1px solid #ddd; padding: 4px 6px; vertical-align: top; }}
tr {{ break-inside: avoid; }} tbody tr:nth-child(even) {{ background: #faf5f7; }}
table.compacta {{ font-size: 8.5pt; }}
code {{ font-family: "DejaVu Sans Mono", monospace; font-size: .86em; background: #f2f2f4; padding: 0 2px; overflow-wrap: anywhere; }}
th code {{ background: transparent; }}
pre {{ font-family: "DejaVu Sans Mono", monospace; font-size: 7.6pt; background: #f4f4f6; border-left: 3px solid {GUINDA};
  padding: 8px 10px; white-space: pre-wrap; overflow-wrap: anywhere; break-inside: avoid; }}
figure {{ margin: 10px 0; text-align: center; break-inside: avoid; }}
figure svg {{ width: 100%; height: auto; }}
figcaption {{ font-size: 8.5pt; color: #666; margin-top: 4px; }}
img.captura {{ width: 82%; border: 1px solid #ccc; }} img.pagina {{ width: 60%; border: 1px solid #ccc; }}
.nota, .aviso {{ border-radius: 4px; padding: 7px 10px; margin: 9px 0; break-inside: avoid; }}
.nota {{ background: #eef4fb; border-left: 3px solid #4a7fb5; }}
.aviso {{ background: #fff6e0; border-left: 3px solid #d99000; }}
ul.casillas {{ list-style: "☐  "; }}
a {{ color: #1a5a96; text-decoration: none; overflow-wrap: anywhere; }}
.portada {{ height: 235mm; display: flex; flex-direction: column; justify-content: center; text-align: center; break-after: page; }}
.portada h1 {{ color: {GUINDA}; font-size: 30pt; margin: 0 0 6px; }}
.portada .sub {{ font-size: 14pt; margin: 4px 0; }}
.portada .caja {{ margin: 34px auto 0; border: 1px solid {GUINDA}; border-radius: 6px; padding: 12px 18px; font-size: 9.5pt; max-width: 150mm; }}
section.hoja {{ break-before: page; }}
.indice {{ break-after: page; }} .indice li {{ list-style: none; padding: 3px 0; border-bottom: 1px dotted #ccc; }}
svg text {{ font-family: Arial, "Liberation Sans", sans-serif; fill: #1d1d1f; }}
svg .t {{ font-size: 12px; font-weight: bold; }} svg .s {{ font-size: 10.5px; fill: #444; }}
svg .e {{ font-size: 10px; fill: #333; paint-order: stroke; stroke: #fff; stroke-width: 3px; }}
svg .z {{ font-size: 11px; font-weight: bold; fill: #555; }} svg .h {{ font-size: 11px; font-weight: bold; fill: #fff; }}
svg .c {{ font-size: 9.5px; }} svg .k {{ font-size: 11px; font-weight: bold; fill: {GUINDA}; }}
"""

portada = f"""<div class="portada"><h1>AsistenteMCP</h1>
<p class="sub">Chatbot académico con agente de IA y servidor MCP</p>
<p class="sub"><b>Guía técnica para la elaboración del informe</b></p>
<p>Backend en Java y Spring Boot · YugabyteDB · MongoDB Atlas · Microsoft Azure</p>
<p>5 de diciembre de 2026</p>
<div class="caja"><b>API publicada</b><br><a href="{URL}/swagger-ui/index.html">{URL}/swagger-ui/index.html</a><br><br>
<b>Código fuente</b><br>https://github.com/KenyaVaz2/AsistenteMCP</div></div>"""
indice = '<div class="indice"><h2>Contenido</h2><ul>' + "".join(f"<li>{t}</li>" for t, _ in secciones) + "</ul></div>"
documento = ('<!DOCTYPE html><html lang="es"><head><meta charset="utf-8"><title>AsistenteMCP · Guía técnica</title>'
             f"<style>{ESTILO}</style></head><body>{portada}{indice}"
             + "".join(f'<section{" class=\"hoja\"" if t.split(".")[0] in ("7", "8", "10", "13") else ""}><h2>{t}</h2>{c}</section>'
                       for t, c in secciones) + "</body></html>")
HTML.write_text(documento, encoding="utf-8")

chrome = shutil.which("google-chrome") or shutil.which("chromium")
if not chrome:
    raise SystemExit("No se encontró Google Chrome ni Chromium.")
with tempfile.TemporaryDirectory() as perfil:
    subprocess.run([chrome, "--headless=new", "--disable-gpu", "--no-first-run", f"--user-data-dir={perfil}",
                    "--no-pdf-header-footer", f"--print-to-pdf={PDF}", HTML.as_uri()],
                   check=True, capture_output=True, timeout=180)
HTML.unlink()
print("PDF generado:", PDF)
