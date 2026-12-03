# Asistente MCP: chatbot académico

Proyecto escolar. Es un chatbot que consulta y modifica información académica
(estudiantes, profesores, materias, grupos, horarios y evaluaciones) mediante
tools MCP, con backend en Java y Spring Boot.

## Arquitectura actual

```text
Frontend React (8080) ──/api/──> agent (5062→5000) ──> Ollama qwen3:8b (11434)
                                     │
                                     └─MCP /mcp──> mcp-server (5000) ──> MySQL / MongoDB
```

| Parte | Función |
|---|---|
| `agent` | Recibe el chat (`POST /chat`), pide la decisión al modelo y ejecuta la tool |
| `mcp-server` | Expone las 13 tools MCP y los endpoints REST (incluidos archivos, expediente PDF y correo); accede a las bases de datos |
| MySQL | Datos relacionales |
| MongoDB | Historial académico y evaluaciones |
| Frontend | Interfaz del chat |

**Tecnologías:** Java 21, Spring Boot 4.2.0, Spring AI (servidor MCP), SDK MCP,
Spring Data JPA y MongoDB, Springdoc (Swagger UI), OpenPDF, Spring Mail, React 19, Vite, MySQL 8.0, MongoDB 8.2, Ollama y Docker.

## Estructura

| Carpeta | Contenido |
|---|---|
| `BACKEND_JAVA/agent` | Servicio del chat |
| `BACKEND_JAVA/mcp-server` | Servidor MCP y API REST |
| `BACKEND_JAVA/compose.yaml` | Levanta todo el sistema |
| `proyectoBackend/poc-mpc/frontend` | Frontend React |
| `proyectoBackend/poc-mpc/db` | Scripts de creación y datos de MySQL y MongoDB |
| `proyectoBackend/poc-mpc/docs` | Documentación del sistema y de la base de datos |

Detalles del backend: [BACKEND_JAVA/README.md](BACKEND_JAVA/README.md).

## Cómo ejecutarlo

Requisitos: Git y Docker con Docker Compose. Para desarrollar, además, JDK 21 y
Node.js 22.12 o posterior.

```bash
git clone https://github.com/KenyaVaz2/AsistenteMCP.git
cd AsistenteMCP

# 1. Crear el archivo de variables y llenar sus valores
cp proyectoBackend/poc-mpc/.env.example proyectoBackend/poc-mpc/.env

# 2. Levantar todo
cd BACKEND_JAVA
docker compose --env-file ../proyectoBackend/poc-mpc/.env up -d --build

# 3. Descargar el modelo (solo la primera vez)
docker exec mcp-ollama ollama pull qwen3:8b

# 4. Crear la tabla de archivos (solo la primera vez)
set -a; . ../proyectoBackend/poc-mpc/.env; set +a
docker exec -i -e MYSQL_PWD="$MYSQL_PASSWORD" mcp-mysql mysql \
  -u "$MYSQL_USER" "$MYSQL_DATABASE" < scripts/crear_tabla_archivos.sql
```

- Frontend: <http://localhost:8080>
- Chat: `POST http://localhost:5062/chat` con `{"message": "..."}`; responde
  `{"response": "...", "toolUsed": "..."}`

Notas:

- El archivo `.env` **no se sube a Git**.
- `compose.yaml` pide una GPU NVIDIA para Ollama. Sin ella, quita localmente el
  bloque `deploy` del servicio `ollama`.
- **No uses `docker compose down -v`**: borra las bases de datos.

### Swagger UI, acceso y correo

En Docker el puerto del `mcp-server` no se publica. Para usar Swagger se ejecuta en local, con
MySQL y MongoDB encendidos:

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
cd ../mcp-server && ./mvnw clean verify  # requiere MySQL y MongoDB encendidos
```

---

## Estado del proyecto

Actualizado el 2 de diciembre de 2026, con base en los requisitos del Segundo Avance.

**Siguiente paso: migrar la base de datos relacional a YugabyteDB.**

### Lo que ya está

- [x] Backend en Spring Boot separado por capas (controller, service, dao, dto, entity)
- [x] Más de 5 entidades en MySQL (10 tablas)
- [x] 13 tools MCP
- [x] Chat con el contrato `POST /chat`, probado desde el navegador
- [x] Endpoints REST en `mcp-server`, documentados con Swagger UI
- [x] Validación de datos y manejo de excepciones
- [x] Archivos de estudiantes: subir, listar, descargar y eliminar (PDF, JPG y PNG)
- [x] Expediente académico en PDF: descarga y guardado bajo solicitud
- [x] Correo con SMTP de Gmail: envío del expediente adjunto y bienvenida al registrar por REST
- [x] Scripts de creación y datos de prueba para MySQL y MongoDB; acentos corregidos
- [x] Ejecución con Docker Compose
- [x] 135 pruebas automáticas aprobadas (105 de `mcp-server`, incluidas las de integración sobre
  bases temporales, y 30 de `agent`)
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

### 1. Base de datos en la nube: YugabyteDB (siguiente)

- [ ] Crear la instancia de YugabyteDB
- [ ] Adaptar `init.sql`, `seed.sql` y `crear_tabla_archivos.sql` de MySQL a PostgreSQL
- [ ] Cambiar el driver y la configuración del `mcp-server`
- [ ] Cargar los datos de prueba
- [ ] Decidir qué hacer con MongoDB: alojarlo en la nube o pasar sus datos a PostgreSQL

### 2. API REST

- [x] Completar la lógica de negocio de Estudiante, Profesor, Materia, Grupo y Programa académico
- [x] Proteger los endpoints con autenticación Bearer

### 3. Despliegue

- [ ] Publicar el backend en Render, Azure, Fly.io o similar
- [ ] Configurar ahí las credenciales de correo como variables de entorno
- [ ] Definir cómo funcionará Ollama: es probable que `qwen3:8b` no quepa en un
  plan gratuito
- [ ] Obtener la URL pública y probarla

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
- [ ] URL del API desplegada y, si hay autenticación, usuario y contraseña de prueba
