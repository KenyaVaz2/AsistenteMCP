# Asistente MCP: chatbot académico

Proyecto escolar. Es un chatbot que consulta y modifica información académica
(estudiantes, profesores, materias, grupos, horarios y evaluaciones) mediante
tools MCP, con backend en Java y Spring Boot.

## Arquitectura

El sistema está publicado en la nube; cada parte vive en un servicio distinto (URLs en
[Aplicación publicada](#aplicación-publicada)):

```text
Front React (Netlify) ──HTTPS──> agent (Azure) ──> Ollama qwen3:8b (Google Colab + túnel cloudflared)
        │                            │
        │                            └─MCP /mcp──> mcp-server (Azure) ──> YugabyteDB Aeon y MongoDB Atlas
        └──────REST (catálogo, horarios, expediente PDF)──────^
```

| Parte | Función |
|---|---|
| `agent` | Recibe el chat (`POST /chat`), pide la decisión al modelo y ejecuta la tool |
| `mcp-server` | Expone las 13 tools MCP y los endpoints REST (incluidos archivos, expediente PDF y correo); accede a las bases de datos |
| YugabyteDB Aeon | Datos relacionales (perfil `cloud`; el perfil `local` usa MySQL) |
| MongoDB Atlas | Historial académico y evaluaciones (perfil `cloud`; el perfil `local` usa MongoDB) |
| Frontend | Chat, catálogo, horarios y reportes (expediente en PDF y envío por correo) |

**Tecnologías:** Java 21, Spring Boot 4.2.0, Spring AI 2.1.0 (servidor MCP), Spring Data JPA y
MongoDB, Spring Security (tokens Bearer), springdoc 3.1.1 (Swagger UI), OpenPDF 2.0.3, Spring Mail con Gmail SMTP, React 19,
Vite 7, YugabyteDB Aeon, MySQL 8.0, MongoDB 8.2 y Atlas 8.0, Ollama y Docker.

Detalle en [BACKEND_JAVA/README.md](BACKEND_JAVA/README.md): las
[13 tools MCP](BACKEND_JAVA/README.md#las-13-tools-mcp),
[API REST y Swagger](BACKEND_JAVA/README.md#api-rest-y-swagger),
[perfiles, variables y certificados](BACKEND_JAVA/README.md#perfiles-de-configuración),
[autenticación](BACKEND_JAVA/README.md#autenticación),
[migraciones](BACKEND_JAVA/README.md#bases-de-datos-en-la-nube),
[resultados de pruebas](BACKEND_JAVA/README.md#pruebas-y-resultados) y
[limitaciones](BACKEND_JAVA/README.md#limitaciones-conocidas).

## Aplicación publicada

| Parte | Dónde | URL |
|---|---|---|
| Frontend (React) | Netlify | <https://stupendous-semolina-24c2ad.netlify.app> |
| `agent` | Azure App Service F1, Chile Central | <https://asistentemcp-agent-cgabbnc3bxadcbb9.chilecentral-01.azurewebsites.net> |
| `mcp-server` y Swagger UI | Azure App Service F1, Chile Central | <https://asistentemcp-dbbqepcsazc2akck.chilecentral-01.azurewebsites.net/swagger-ui/index.html> |
| Modelo de lenguaje (Ollama) | Google Colab con GPU, bajo demanda | [Notebook en Colab](https://colab.research.google.com/drive/1N-wl-E0TIB_3xJD7Eaw4gpR2LCrC8CpI?usp=sharing) (copia en [`BACKEND_JAVA/colab/ollama_colab.ipynb`](BACKEND_JAVA/colab/ollama_colab.ipynb)) |

Todo exige un token Bearer (`API_AUTH_TOKEN`), que se entrega por separado: no está en el
repositorio. El frontend lo pide al entrar.

**Cómo probar**

1. **Catálogo, horarios, reportes (expediente PDF y correo) y Swagger:** funcionan de inmediato con
   el token; no dependen del modelo.
2. **Chat:** el modelo corre en Colab y hay que encenderlo. Abrir el [notebook](https://colab.research.google.com/drive/1N-wl-E0TIB_3xJD7Eaw4gpR2LCrC8CpI?usp=sharing),
   elegir **GPU T4** (Entorno de ejecución → Cambiar tipo de entorno de ejecución), ejecutar todo y
   pegar el token cuando lo pida. El notebook instala Ollama, descarga `qwen3:8b`, abre el túnel y
   le avisa al agent su URL (`POST /admin/ollama`); tarda unos minutos la primera vez. Mientras se
   prueba, la pestaña de Colab debe seguir abierta. Si el agent se reinicia o Colab desconecta, hay
   que ejecutar de nuevo el notebook.
3. Una sola persona a la vez debe ejecutar el notebook: el agent usa la última URL que recibe.

El agent y el `mcp-server` corren en el plan gratuito F1 (sin *Always On*): la primera petición tras
un rato sin uso tarda más.

**Modelo de datos:** [Diccionario de datos](BACKEND_JAVA/docs/Diccionario_de_datos.md) (10 tablas de
YugabyteDB, 3 colecciones de MongoDB Atlas y el diagrama entidad-relación; también en
[PDF](BACKEND_JAVA/docs/Diccionario_de_datos.pdf)). El script SQL de la entrega (DDL y DML) va en la
carpeta de Drive y en el informe.

**Guía técnica en PDF** (arquitectura, bases de datos, nube, pruebas de uso y apoyo para el
informe): [BACKEND_JAVA/docs/Guia_AsistenteMCP.pdf](BACKEND_JAVA/docs/Guia_AsistenteMCP.pdf).

## Estructura

| Carpeta | Contenido |
|---|---|
| `BACKEND_JAVA/agent` | Servicio del chat |
| `BACKEND_JAVA/mcp-server` | Servidor MCP y API REST |
| `BACKEND_JAVA/compose.yaml` | Levanta todo el sistema |
| `BACKEND_JAVA/docs` | Guía técnica en PDF y su generador; diccionario de datos (`Diccionario_de_datos.md` y `.pdf`, generado con `docs/diccionario/generar.py`) |
| `BACKEND_JAVA/colab` | Notebook de Colab que enciende Ollama y lo conecta con el agent en Azure |
| `BACKEND_JAVA/frontend` | Frontend React: chat, catálogo, horarios y reportes (copia ampliada del original) |
| `proyectoBackend/poc-mpc/db` | Scripts de creación y datos de MySQL y MongoDB |
| `proyectoBackend/poc-mpc/docs` | Documentación del sistema y de la base de datos |

Detalles del backend: [BACKEND_JAVA/README.md](BACKEND_JAVA/README.md).

## Cómo ejecutarlo

Requisitos: Git y Docker con Docker Compose. Para desarrollar, además, JDK 21 y Node.js 22.12 o
posterior. Por defecto se usan las bases locales (perfil `local`); para YugabyteDB y MongoDB Atlas
(perfil `cloud`) ver [BACKEND_JAVA/README.md](BACKEND_JAVA/README.md#perfiles-de-configuración).
En una instalación local nueva hay que crear la tabla `archivos` con
`BACKEND_JAVA/scripts/crear_tabla_archivos.sql`.

```bash
git clone https://github.com/KenyaVaz2/AsistenteMCP.git
cd AsistenteMCP

# 1. Crear los archivos de variables y llenar sus valores (incluidos API_AUTH_TOKEN y
#    MCP_AUTH_TOKEN en secretos.properties: dos valores distintos de `openssl rand -hex 32`)
cp proyectoBackend/poc-mpc/.env.example proyectoBackend/poc-mpc/.env
cp BACKEND_JAVA/mcp-server/secretos.properties.example BACKEND_JAVA/mcp-server/secretos.properties

# 2. Levantar todo
cd BACKEND_JAVA
docker compose --env-file ../proyectoBackend/poc-mpc/.env \
  --env-file mcp-server/secretos.properties up -d --build

# 3. Descargar el modelo (solo la primera vez)
docker exec mcp-ollama ollama pull qwen3:8b
```

- Frontend: <http://localhost:8080>
- Chat: `POST http://localhost:5062/chat` con `{"message": "..."}` y la cabecera
  `Authorization: Bearer <API_AUTH_TOKEN>`; responde `{"response": "...", "toolUsed": "..."}`

Notas:

- Los archivos `.env` y `secretos.properties` **no se suben a Git**.
- `compose.yaml` pide una GPU NVIDIA para Ollama. Sin ella, quita localmente el
  bloque `deploy` del servicio `ollama`.
- **No uses `docker compose down -v`**: borra las bases de datos.

### Swagger UI, acceso y correo

En Docker el puerto del `mcp-server` no se publica. Para usar Swagger se ejecuta en local, con
las bases del perfil activo disponibles:

```bash
cd BACKEND_JAVA/mcp-server
SERVER_ADDRESS=127.0.0.1 ./mvnw spring-boot:run   # http://localhost:5000/swagger-ui/index.html
```

Configura `API_AUTH_TOKEN` para el chat y las llamadas REST, y `MCP_AUTH_TOKEN` para la
conexión entre el agente y el servidor MCP. En Swagger UI abre **Authorize** e introduce el valor
de `API_AUTH_TOKEN`.
Consulta [la configuración de autenticación](BACKEND_JAVA/README.md#autenticación) para el arranque
local y con Docker.

Para enviar correos, crear `BACKEND_JAVA/mcp-server/secretos.properties` (**no se sube a Git**)
con `GMAIL_USER` y `GMAIL_APP_PASSWORD` (contraseña de aplicación de Google).

### Pruebas

Desde `BACKEND_JAVA`:

```bash
cd agent && ./mvnw clean verify          # no requiere servicios
cd ../mcp-server && ./mvnw clean verify  # requiere las bases del perfil activo
```

---

## Estado del proyecto

Actualizado el 14 de diciembre de 2026. Con la nueva consigna (frontend y backend alojados con URL),
todo el sistema quedó publicado: frontend en Netlify, `agent` y `mcp-server` en Azure, y el modelo
en Google Colab (ver [Aplicación publicada](#aplicación-publicada)).

**Siguiente paso:** entregar el notebook de Colab y el token al docente, y preparar el informe y
los documentos de entrega.

### Lo que ya está

- [x] Backend en Spring Boot separado por capas (controller, service, dao, dto, entity)
- [x] Más de 5 entidades en la base relacional
- [x] 13 tools MCP
- [x] Chat con el contrato `POST /chat`, probado desde el navegador
- [x] Endpoints REST en `mcp-server`, documentados con Swagger UI
- [x] Validación de datos y manejo de excepciones
- [x] Archivos de estudiantes: subir, listar, descargar y eliminar (PDF, JPG y PNG)
- [x] Expediente académico en PDF: descarga y guardado bajo solicitud
- [x] Correo con SMTP de Gmail: envío del expediente adjunto y bienvenida al registrar por REST
- [x] Scripts de creación y datos de prueba para MySQL y MongoDB; acentos corregidos
- [x] Ejecución con Docker Compose
- [x] CRUD REST de cinco entidades: estudiante, profesor, materia, grupo y programa académico
- [x] Acceso a la API REST y a `/mcp` protegido con tokens Bearer
- [x] Pruebas automáticas aprobadas en los perfiles `local` y `cloud` sobre bases temporales
  (`mcp-server`, incluidas las de integración) y 49 del `agent` (CORS, registro de la URL del modelo y chat)
- [x] Migración a YugabyteDB (201,409 registros) y a MongoDB Atlas (179,702 documentos),
  verificadas y con referencias correctas
- [x] Código integrado probado contra la nube, con escrituras controladas: CRUD de las cinco
  entidades, 13 tools, autenticación, archivos, PDF, Swagger y un envío real de correo (127/127
  comprobaciones); los datos originales quedaron idénticos
- [x] Despliegue del `mcp-server` en Azure App Service F1 (Chile Central)
- [x] Despliegue del `agent` en Azure y del frontend en Netlify (2026-12-14), con CORS configurable
  (`CORS_ALLOWED_ORIGINS`) en ambos servicios
- [x] Notebook de Colab que enciende Ollama (`qwen3:8b`) y registra su túnel en el agent
  (`POST /admin/ollama`, solo URLs `https://*.trycloudflare.com` y con token)
- [x] Catálogo y horarios en el frontend, que consultan el `mcp-server` directo
- [x] [Diccionario de datos](BACKEND_JAVA/docs/Diccionario_de_datos.md) y diagrama entidad-relación
- [x] Guía técnica en PDF
- [x] Código en GitHub

### Cobertura actual de la API REST

| Entidad | Consultar | Crear | Actualizar | Eliminar |
|---|:---:|:---:|:---:|:---:|
| Estudiante | ✅ listado y por boleta | ✅ | ✅ | ✅ |
| Archivo | ✅ por estudiante | ✅ | ❌ | ✅ |
| Evaluaciones (MongoDB) | ✅ | ✅ | ❌ | ❌ |
| Profesor | ✅ listado y por número de empleado | ✅ | ✅ | ✅ |
| Materia | ✅ listado y por clave | ✅ | ✅ | ✅ |
| Grupo | ✅ listado y por clave y periodo | ✅ | ✅ | ✅ |
| Horario | ✅ por estudiante | ❌ | ❌ | ❌ |
| Programa académico | ✅ listado y por clave | ✅ | ✅ | ✅ |
| Salón | ❌ | ❌ | ❌ | ❌ |
| Inscripción | ❌ | ❌ | ❌ | ❌ |

También hay consultas de expediente, historial y carga académica.

## Lo que falta

### 1. Escritura en la nube

- [x] Instancia de YugabyteDB, migración y perfiles `local` y `cloud`
- [x] Pruebas de escritura controladas en la nube ([resultados](BACKEND_JAVA/PLAN_ETAPA_D.md))
- [x] Permisos de escritura de `mcp_user` concedidos de nuevo (2026-12-04)
- [ ] Retirar esos permisos y cambiar el token al terminar la evaluación

### 2. API REST

- [x] Completar la lógica de negocio de Estudiante, Profesor, Materia, Grupo y Programa académico
- [x] Proteger los endpoints con autenticación Bearer

### 3. Despliegue

Publicado en la nube (2026-12-14): `mcp-server` y `agent` en Microsoft Azure App Service F1
(Chile Central, Java 21), frontend en Netlify y Ollama en Google Colab con un túnel de cloudflared.
`mcp-server` es el único que envía correo (Gmail SMTP). Procedimiento y resultado del `mcp-server`:
[BACKEND_JAVA/DESPLIEGUE_AZURE.md](BACKEND_JAVA/DESPLIEGUE_AZURE.md).

- [x] Crear la aplicación y configurar variables (incluidos los tokens) y certificado
- [x] Permitir las IP de salida de Azure en YugabyteDB y Atlas
- [x] Obtener la [URL pública](https://asistentemcp-dbbqepcsazc2akck.chilecentral-01.azurewebsites.net/swagger-ui/index.html) y probarla en solo lectura (16/16)
- [x] Probar desde la URL pública la escritura, los archivos y el envío de correo (2026-12-05, 16/16;
  correo recibido)
- [x] Pantalla **Reportes** en el frontend: descargar el expediente en PDF y enviarlo por correo
- [x] Publicar el `agent` en Azure y el frontend en Netlify; probado de punta a punta desde el
  navegador con el modelo en Colab
- [ ] Confirmar con el docente que React (en lugar de Angular) cumple el requisito del frontend

### 4. Pruebas por completar

- [ ] Probar las 13 consultas con el modelo real
- [ ] Comprobar que "Consulta las evaluaciones detalladas del estudiante con ID
  interno 3" (sin periodo) no ejecute ninguna tool
- [ ] Probar el tiempo de espera real de Ollama

### 5. Entregables para Moodle

- [ ] Informe en PDF: arquitectura desplegada, diagrama de base de datos y
  evidencias de correo, archivos y Swagger UI (falta actualizarlo con la arquitectura en la nube)
- [x] Diccionario de datos ([MD](BACKEND_JAVA/docs/Diccionario_de_datos.md) y
  [PDF](BACKEND_JAVA/docs/Diccionario_de_datos.pdf)) y modelo entidad-relación (en el diccionario y en el informe)
- [ ] Script SQL actualizado (DDL y DML)
- [ ] Enlace al código fuente (si el repositorio es privado, dar acceso al docente)
- [ ] Documento con las credenciales de la base de datos en la nube
  (**no subirlo a Git**)
- [ ] [URL del API desplegada](#api-publicada) (lista) y credencial de prueba: la API usa un token (`API_AUTH_TOKEN`), no
  usuario y contraseña; confirmar con el docente que es suficiente
