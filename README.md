# Asistente MCP: chatbot académico

Proyecto escolar. Es un chatbot que consulta y modifica información académica
(estudiantes, profesores, materias, grupos, horarios y evaluaciones) mediante
tools MCP, con backend en Java y Spring Boot.

## Arquitectura actual

```text
Frontend React (8080) ──/api/──> agent (5062→5000) ──> Ollama qwen3:8b (11434)
                                     │
                                     └─MCP /mcp──> mcp-server (5000) ──> MySQL y MongoDB (local) o YugabyteDB y Atlas (cloud)
```

| Parte | Función |
|---|---|
| `agent` | Recibe el chat (`POST /chat`), pide la decisión al modelo y ejecuta la tool |
| `mcp-server` | Expone las 13 tools MCP y los endpoints REST (incluidos archivos, expediente PDF y correo); accede a las bases de datos |
| MySQL / YugabyteDB Aeon | Datos relacionales (perfil `local` / `cloud`) |
| MongoDB / MongoDB Atlas | Historial académico y evaluaciones (perfil `local` / `cloud`) |
| Frontend | Interfaz del chat |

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

## API publicada

El `mcp-server` está desplegado en Microsoft Azure App Service (plan F1, **región Chile Central**):

- Swagger UI: <https://asistentemcp-dbbqepcsazc2akck.chilecentral-01.azurewebsites.net/swagger-ui/index.html>
- La API exige un token Bearer, que se entrega por separado (no está en el repositorio).

**Guía técnica en PDF** (arquitectura, bases de datos, nube, pruebas de uso y apoyo para el
informe): [BACKEND_JAVA/docs/Guia_AsistenteMCP.pdf](BACKEND_JAVA/docs/Guia_AsistenteMCP.pdf).

## Estructura

| Carpeta | Contenido |
|---|---|
| `BACKEND_JAVA/agent` | Servicio del chat |
| `BACKEND_JAVA/mcp-server` | Servidor MCP y API REST |
| `BACKEND_JAVA/compose.yaml` | Levanta todo el sistema |
| `BACKEND_JAVA/docs` | Guía técnica en PDF y su generador |
| `BACKEND_JAVA/frontend` | Frontend React: chat y pantalla de reportes (copia ampliada del original) |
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

Actualizado el 5 de diciembre de 2026, con base en los requisitos del Segundo Avance.

Las etapas de desarrollo, migración, integración y pruebas contra las bases en la nube están
concluidas e integradas en `main`. El 5 de diciembre se desplegó el `mcp-server` en Azure y pasó las
pruebas públicas de solo lectura (16/16).

**Siguiente paso: probar escritura, archivos y correo desde la URL pública y reunir las
evidencias.**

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
- [x] 137 pruebas automáticas aprobadas en los perfiles `local` y `cloud` sobre bases temporales
  (107 de `mcp-server`, incluidas las de integración, y 30 de `agent`)
- [x] Migración a YugabyteDB (201,409 registros) y a MongoDB Atlas (179,702 documentos),
  verificadas y con referencias correctas
- [x] Código integrado probado contra la nube, con escrituras controladas: CRUD de las cinco
  entidades, 13 tools, autenticación, archivos, PDF, Swagger y un envío real de correo (127/127
  comprobaciones); los datos originales quedaron idénticos
- [x] Despliegue del `mcp-server` en Azure App Service F1 (Chile Central)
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

Publicado **solo el `mcp-server`** en Microsoft Azure App Service F1 (Chile Central) con Java 21 y
Gmail SMTP. El frontend, el `agent` y Ollama no se publican.
Procedimiento y resultado: [BACKEND_JAVA/DESPLIEGUE_AZURE.md](BACKEND_JAVA/DESPLIEGUE_AZURE.md).

- [x] Crear la aplicación y configurar variables (incluidos los tokens) y certificado
- [x] Permitir las IP de salida de Azure en YugabyteDB y Atlas
- [x] Obtener la [URL pública](https://asistentemcp-dbbqepcsazc2akck.chilecentral-01.azurewebsites.net/swagger-ui/index.html) y probarla en solo lectura (16/16)
- [x] Probar desde la URL pública la escritura, los archivos y el envío de correo (2026-12-05, 16/16;
  falta confirmar la recepción del correo y tomar la captura)
- [x] Pantalla **Reportes** en el frontend: descargar el expediente en PDF y enviarlo por correo

### 4. Pruebas por completar

- [ ] Probar las 13 consultas con el modelo real
- [ ] Comprobar que "Consulta las evaluaciones detalladas del estudiante con ID
  interno 3" (sin periodo) no ejecute ninguna tool
- [ ] Probar el tiempo de espera real de Ollama

### 5. Entregables para Moodle

- [ ] Informe en PDF: arquitectura desplegada, diagrama de base de datos y
  evidencias de correo, archivos y Swagger UI
- [ ] Script SQL actualizado (DDL y DML)
- [ ] Enlace al código fuente (si el repositorio es privado, dar acceso al docente)
- [ ] Documento con las credenciales de la base de datos en la nube
  (**no subirlo a Git**)
- [ ] [URL del API desplegada](#api-publicada) (lista) y credencial de prueba: la API usa un token (`API_AUTH_TOKEN`), no
  usuario y contraseña; confirmar con el docente que es suficiente
