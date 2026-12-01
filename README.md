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
| `mcp-server` | Expone las 13 tools MCP y los endpoints REST; accede a las bases de datos |
| MySQL | Datos relacionales |
| MongoDB | Historial académico y evaluaciones |
| Frontend | Interfaz del chat |

**Tecnologías:** Java 21, Spring Boot 4.2.0, Spring AI (servidor MCP), SDK MCP,
Spring Data JPA y MongoDB, React 19, Vite, MySQL 8.0, MongoDB 8.2, Ollama y Docker.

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
```

- Frontend: <http://localhost:8080>
- Chat: `POST http://localhost:5062/chat` con `{"message": "..."}`; responde
  `{"response": "...", "toolUsed": "..."}`

Notas:

- El archivo `.env` **no se sube a Git**.
- `compose.yaml` pide una GPU NVIDIA para Ollama. Sin ella, quita localmente el
  bloque `deploy` del servicio `ollama`.
- **No uses `docker compose down -v`**: borra las bases de datos.

### Pruebas

Desde `BACKEND_JAVA`:

```bash
cd agent && ./mvnw clean verify          # no requiere servicios
cd ../mcp-server && ./mvnw clean verify  # requiere MySQL y MongoDB encendidos
```

---

## Estado del proyecto

Revisado el 1 de diciembre de 2026, con base en los requisitos del Segundo Avance.

### Lo que ya está

- [x] Backend en Spring Boot separado por capas (controller, service, dao, dto, entity)
- [x] Más de 5 entidades en MySQL (9 tablas)
- [x] 13 tools MCP
- [x] Chat con el contrato `POST /chat`
- [x] Endpoints REST en `mcp-server`
- [x] Validación de datos y manejo de excepciones
- [x] Scripts de creación y datos de prueba para MySQL y MongoDB
- [x] Ejecución con Docker Compose
- [x] 47 pruebas automáticas aprobadas (29 de `agent` y 18 de `mcp-server`)
- [x] Código en GitHub

### Cobertura actual de la API REST

| Entidad | Consultar | Crear | Actualizar | Eliminar |
|---|:---:|:---:|:---:|:---:|
| Estudiante | ✅ por boleta | ✅ | ✅ | ✅ |
| Evaluaciones (MongoDB) | ✅ | ✅ | ❌ | ❌ |
| Profesor | ✅ por número de empleado | ❌ | ❌ | ❌ |
| Materia | ✅ por clave | ❌ | ❌ | ❌ |
| Grupo | ✅ por clave | ❌ | ❌ | ❌ |
| Horario | ✅ por estudiante | ❌ | ❌ | ❌ |
| Programa académico | ❌ | ❌ | ❌ | ❌ |
| Salón | ❌ | ❌ | ❌ | ❌ |
| Inscripción | ❌ | ❌ | ❌ | ❌ |

También hay consultas de expediente, historial y carga académica. No hay
endpoints para listar todos los registros de una entidad.

## Lo que falta

### 1. Base de datos en la nube

- [ ] Elegir Supabase o YugabyteDB y crear la instancia
- [ ] Adaptar `init.sql` y `seed.sql` de MySQL a PostgreSQL
- [ ] Cambiar el driver y la configuración del `mcp-server`
- [ ] Cargar los datos de prueba
- [ ] Decidir qué hacer con MongoDB: alojarlo en la nube o pasar sus datos a PostgreSQL

### 2. API REST

- [ ] Completar la lógica de negocio de al menos 5 entidades. Propuesta:
  Estudiante, Profesor, Materia, Grupo y Programa académico
- [ ] Proteger los endpoints: hoy **no tienen autenticación**

### 3. Documentación con Swagger

- [ ] Agregar Springdoc OpenAPI (Swagger UI)
- [ ] Documentar endpoints, parámetros y formatos de respuesta

### 4. Archivos

- [ ] Subir, almacenar y recuperar archivos (por definir: por ejemplo, documentos
  del estudiante)

### 5. Correo

- [ ] Envío automático con SMTP de Gmail (por definir: por ejemplo, al registrar
  un estudiante)
- [ ] Guardar la contraseña de aplicación como variable de entorno, no en el código

### 6. Despliegue

- [ ] Publicar el backend en Render, Azure, Fly.io o similar
- [ ] Definir cómo funcionará Ollama: es probable que `qwen3:8b` no quepa en un
  plan gratuito
- [ ] Obtener la URL pública y probarla

### 7. Pruebas y correcciones

- [ ] Probar las 13 consultas con el modelo real
- [ ] Comprobar que "Consulta las evaluaciones detalladas del estudiante con ID
  interno 3" (sin periodo) no ejecute ninguna tool
- [ ] Probar la interfaz en un navegador
- [ ] Probar el tiempo de espera real de Ollama
- [ ] Corregir los acentos de los datos de MySQL (ver
  [BACKEND_JAVA/README.md](BACKEND_JAVA/README.md#pendiente-acentos-en-los-datos-de-mysql))

### 8. Entregables para Moodle

- [ ] Informe en PDF: arquitectura desplegada, diagrama de base de datos y
  evidencias de correo, archivos y Swagger UI
- [ ] Script SQL actualizado (DDL y DML)
- [ ] Enlace al código fuente (si el repositorio es privado, dar acceso al docente)
- [ ] Documento con las credenciales de la base de datos en la nube
  (**no subirlo a Git**)
- [ ] URL del API desplegada y, si hay autenticación, usuario y contraseña de prueba
