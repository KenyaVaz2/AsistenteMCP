# Backend Java del chatbot académico

Servicios `mcp-server` y `agent` en Java 21 + Spring Boot 4.2.0, y el frontend en `frontend/`.
Los scripts de las bases de datos locales están en `../proyectoBackend/poc-mpc`.

## Contenido

- [Arquitectura](#arquitectura) · [Tecnologías](#tecnologías-y-versiones) ·
  [Las 13 tools MCP](#las-13-tools-mcp)
- [Perfiles de configuración](#perfiles-de-configuración) ·
  [Ejecutar con Docker](#ejecutar-todo-con-docker) · [Desarrollo local](#desarrollo-local) ·
  [Autenticación](#autenticación)
- [Bases de datos en la nube](#bases-de-datos-en-la-nube) ·
  [Pruebas y resultados](#pruebas-y-resultados)
- [API REST y Swagger](#api-rest-y-swagger) · [Archivos](#archivos-de-estudiantes-no-son-tools-mcp) ·
  [PDF](#expediente-académico-en-pdf-no-es-tool-mcp) · [Correo](#correo-gmail-smtp-no-es-tool-mcp)
- [Despliegue en Azure](#despliegue-en-azure) · [Guía en PDF](docs/Guia_AsistenteMCP.pdf) ·
  [Limitaciones](#limitaciones-conocidas) · [Pendientes](#actividades-pendientes)

## Arquitectura

```text
Frontend React (8080) ──/api/──> agent (5062→5000) ──> Ollama qwen3:8b (11434)
                                     │
                                     └─MCP /mcp──> mcp-server (5000) ─┬─ local: MySQL + MongoDB
                                                    + API REST        └─ cloud: YugabyteDB + Atlas
                                                    + Swagger UI
                                                    + Gmail SMTP (587)
```

El `agent` interpreta el mensaje con el modelo, valida la decisión y llama a una tool. El
`mcp-server` es el único servicio que accede a las bases de datos.

## Tecnologías y versiones

| Componente | Versión |
|---|---|
| Java | 21 |
| Spring Boot | 4.2.0 |
| Spring AI (servidor MCP) / SDK MCP | 2.1.0 / 2.2.0 |
| Spring Data JPA / Hibernate | 4.2.0 / 7.4.15 |
| Spring Data MongoDB / driver MongoDB | 5.2.0 / 5.13.0 |
| Spring Security (resource server, tokens opacos) | 7.2.0 |
| Controladores JDBC | PostgreSQL 42.7.14, MySQL Connector/J 26.10.0 |
| springdoc OpenAPI / Swagger UI | 3.1.1 / 5.32.14 |
| OpenPDF | 2.0.3 |
| Apache Tomcat | 11.0.27 |
| Frontend | React 19, Vite 7 |
| Bases locales | MySQL 8.0, MongoDB 8.2 |
| Bases en la nube | YugabyteDB Aeon (PostgreSQL 15.12, YB 2026.1.3.1), MongoDB Atlas 8.0 |
| Modelo | Ollama `qwen3:8b` |

## Las 13 tools MCP

| Tool | Tipo | Datos | Endpoint REST equivalente |
|---|---|---|---|
| `consultar_estudiante` | Consulta | Relacional | `GET /estudiantes/{boleta}` |
| `consultar_historial` | Consulta | MongoDB | `GET /historial/{estudianteId}` |
| `consultar_expediente` | Consulta | Ambas | `GET /expedientes/{boleta}` |
| `consultar_profesor` | Consulta | Relacional | `GET /profesores/{numeroEmpleado}` |
| `consultar_materia` | Consulta | Relacional | `GET /materias/{clave}` |
| `consultar_grupo` | Consulta | Relacional | `GET /grupos/{claveGrupo}?periodo=` |
| `consultar_horario_estudiante` | Consulta | Relacional | `GET /horarios/{boleta}?periodo=` |
| `consultar_evaluaciones` | Consulta | MongoDB | `GET /evaluaciones/{estudianteId}?periodo=` |
| `consultar_carga_academica` | Consulta | Ambas | `GET /cargaAcademica/{boleta}?periodo=` |
| `registrar_estudiante` | Escritura | Relacional | `POST /estudiantes/registrarEstudiante` |
| `actualizar_estudiante` | Escritura | Relacional | `PATCH /estudiantes/actualizarEstudiante/{boleta}` |
| `eliminar_estudiante` | Escritura | Relacional | `DELETE /estudiantes/eliminarEstudiante/{boleta}` |
| `registrar_evaluacion` | Escritura | MongoDB (`evaluaciones`) | `POST /evaluaciones/registrarEvaluacion` |

## Perfiles de configuración

| | `local` (predeterminado) | `cloud` |
|---|---|---|
| Relacional | MySQL (`mcp-mysql`, puerto 3307) | YugabyteDB Aeon, base `asistente_mcp`, `verify-full` |
| MongoDB | local (`mcp-mongodb`, puerto 27017) | MongoDB Atlas, base `escuela` (`mongodb+srv`) |
| Pool de conexiones | el de Spring (10) | máximo 5 |
| Activación | no requiere nada | `SPRING_PROFILES_ACTIVE=cloud` |

Lo común (puerto, MCP, Swagger, correo, `ddl-auto=none`) está en `application.properties`; las
conexiones, en `application-local.properties` y `application-cloud.properties`. Las dos parejas
de bases **no se sincronizan**: lo que se guarda en una no aparece en la otra.

Estado (2026-12-03): ambos perfiles probados contra bases temporales, y `cloud` probado además
contra la nube, incluidas escrituras controladas (ver [Pruebas y resultados](#pruebas-y-resultados)).

### Credenciales del perfil `cloud`

Van en `mcp-server/secretos.properties` (excluido de git y de la imagen; `chmod 600`); ver
`secretos.properties.example`:

```properties
YB_HOST=<host del clúster>
YB_USER=mcp_user
YB_PASSWORD=<contraseña de mcp_user>
ATLAS_HOST=<clúster>.mongodb.net
ATLAS_USER=<usuario de la aplicación en Atlas>
ATLAS_PASSWORD=<su contraseña>
```

Sin espacios alrededor del `=` ni comillas. En las contraseñas evita `$`, `\` y las comillas
(Docker y Spring los interpretan distinto). Opcionales: `YB_PORT` (5433), `YB_DATABASE`
(`asistente_mcp`), `YB_SSLROOTCERT` (`~/.postgresql/root.crt`) y `ATLAS_DATABASE` (`escuela`).

- **YugabyteDB:** `mcp_user` lo crea `scripts/yugabyte/crear_mcp_user.sql` (solo lectura). La
  contraseña se asigna desde una terminal; `psql` pide la de `admin` y luego la nueva:

  ```bash
  psql "host=<host> port=5433 user=admin dbname=asistente_mcp sslmode=verify-full sslrootcert=$HOME/.postgresql/root.crt" -c '\password mcp_user'
  ```

  La escritura se habilita con `scripts/yugabyte/permisos_escritura_mcp_user.sql`
  (se concedió para las pruebas del 2026-12-03 y se retiró al terminarlas).
- **MongoDB Atlas:** en *Database Access* crea un usuario para la aplicación con el privilegio
  `read` sobre `escuela`, **dejando vacío el campo de colección** (si se escribe un nombre, el
  permiso queda limitado a esa colección). La escritura solo se necesita en `evaluaciones`. No
  uses el administrador.
- En ambas consolas debe estar permitida tu IP actual (cambia al cambiar de red).
- **Certificado:** descarga el del clúster desde la consola de YugabyteDB Aeon en
  `~/.postgresql/root.crt` (la conexión usa `sslmode=verify-full`). Atlas usa TLS con
  `mongodb+srv` y no requiere archivo. El certificado no se sube a Git.

### Variables de entorno

| Variable | Perfil | Uso |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | ambos | `local` (predeterminado) o `cloud` |
| `MYSQL_HOST`, `MYSQL_PORT`, `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD` | local | MySQL |
| `MONGO_HOST`, `MONGO_PORT`, `MONGO_DATABASE`, `MONGO_USER`, `MONGO_PASSWORD` | local | MongoDB |
| `YB_HOST`, `YB_PORT`, `YB_DATABASE`, `YB_USER`, `YB_PASSWORD`, `YB_SSLROOTCERT` | cloud | YugabyteDB |
| `ATLAS_HOST`, `ATLAS_DATABASE`, `ATLAS_USER`, `ATLAS_PASSWORD` | cloud | MongoDB Atlas |
| `API_AUTH_TOKEN`, `MCP_AUTH_TOKEN` | ambos | [Autenticación](#autenticación) (obligatorios) |
| `GMAIL_USER`, `GMAIL_APP_PASSWORD` | ambos | Correo (opcional) |
| `REPORTES_ZONA_HORARIA` | ambos | Zona horaria del PDF (`America/Mexico_City`) |
| `SERVER_ADDRESS`, `JPA_SHOW_SQL` | ambos | Interfaz de escucha y registro de SQL |

Los archivos privados (`secretos.properties`, `atlas-credentials.env`, `.env`) están excluidos de
Git y deben tener permisos `600`.

El esquema, la carga y las diferencias con MySQL están en
[`scripts/yugabyte/README.md`](scripts/yugabyte/README.md); la copia en Atlas, en
[`scripts/atlas/README.md`](scripts/atlas/README.md).

## Frontend

`frontend/` es una copia de `../proyectoBackend/poc-mpc/frontend` (el original no se modifica) con
la pantalla **Reportes** (menú lateral): se escribe una boleta y se puede **Descargar PDF** o
**Enviar por correo**, con confirmación previa. No pasa por el `agent` ni por el modelo.

nginx reenvía al `mcp-server` únicamente `/reportes-api/estudiantes/{boleta}/reporte` y
`/reportes-api/estudiantes/{boleta}/enviarExpediente`, con el mismo `API_AUTH_TOKEN` del chat
(en `npm run dev` lo hace el proxy de Vite hacia `localhost:5000`). Funciona con el sistema local,
en cualquiera de los dos perfiles; no se conecta a la URL de Azure.

Probado el 2026-12-05 en contenedores temporales (bases desechables y SMTP falso): 15/15 en Chrome;
sin token 401 y otras rutas bloqueadas.

## Ejecutar todo con Docker

Guía paso a paso para probar Swagger y el chat: [`docs/Guia_de_prueba.pdf`](docs/Guia_de_prueba.pdf).
En equipos sin GPU NVIDIA se añade `-f compose.yaml -f compose.sin-gpu.yaml` (el modelo corre en CPU, más lento).

Desde esta carpeta:

```bash
ENV="--env-file ../proyectoBackend/poc-mpc/.env --env-file mcp-server/secretos.properties"
docker compose $ENV up -d --build                              # perfil local
SPRING_PROFILES_ACTIVE=cloud docker compose $ENV up -d --build  # perfil cloud
docker compose $ENV ps
docker compose $ENV logs -f agent mcp-server
docker compose $ENV stop
```

El certificado se monta en solo lectura desde `~/.postgresql/root.crt` (o la ruta de `YB_CERT`).
`mysql` y `mongodb` se levantan en ambos perfiles.

El proyecto de Docker se llama `poc-mpc`, igual que otras copias del sistema original: `up` desde
aquí **reemplaza sus contenedores** (los volúmenes se conservan).

- Frontend: <http://localhost:8080>
- Agent: <http://localhost:5062> (`POST /chat`, `GET /test/mcp/tools`)
- El modelo vive en el volumen `mcp_ollama_data`. En una instalación nueva:
  `docker exec mcp-ollama ollama pull qwen3:8b`

**No uses `docker compose down -v`**: borra las bases de datos.

## Desarrollo local

```bash
# 1. Bases locales y Ollama (en perfil cloud basta Ollama)
docker start mcp-mysql mcp-mongodb mcp-ollama

# 2. MCP Server (puerto 5000); para la nube, antepón SPRING_PROFILES_ACTIVE=cloud
cd mcp-server && ./mvnw spring-boot:run

# 3. Agent (puerto 5062), en otra terminal, con los mismos tokens
export API_AUTH_TOKEN=... MCP_AUTH_TOKEN=...
cd agent && ./mvnw spring-boot:run

# 4. Frontend con Vite (puerto 5173), opcional
cd frontend && npm ci && npm run dev
```

El `mcp-server` lee las credenciales de variables de entorno o de
`../../proyectoBackend/poc-mpc/.env` (relativo a la carpeta `mcp-server`; un archivo
`mcp-server/.env` tiene prioridad sobre el primero). En IntelliJ, el *Working directory* de la
configuración de ejecución debe ser la carpeta `mcp-server`.

Swagger UI queda en <http://localhost:5000/swagger-ui/index.html>. Para limitar el acceso al
equipo local, inicia el servidor con `SERVER_ADDRESS=127.0.0.1 ./mvnw spring-boot:run`.
Las credenciales de correo se leen de `mcp-server/secretos.properties` (ver la sección de correo).

Para el agent se pueden cambiar `MCP_SERVER_URL`, `OLLAMA_BASE_URL`, `OLLAMA_MODEL`,
`CORS_ALLOWED_ORIGINS` y `SERVER_PORT`.

## Autenticación

La API REST y `/mcp` exigen un token fijo en `Authorization: Bearer <token>`. No hay usuarios,
inicio de sesión ni JWT.

| Variable | Da acceso a | La usan |
|---|---|---|
| `API_AUTH_TOKEN` | API REST académica, chat y diagnóstico de herramientas del `agent` | `mcp-server`, `agent`, el chat y Swagger |
| `MCP_AUTH_TOKEN` | Solo el transporte `/mcp` | `mcp-server` y `agent` |

- Genera dos tokens distintos (`openssl rand -hex 32`). Si son iguales, `mcp-server` no arranca; si
  uno queda vacío, ese acceso queda cerrado.
- Guárdalos en `mcp-server/secretos.properties`, que lee el `mcp-server` en local y Compose con
  `--env-file`. Al ejecutar el `agent` fuera de Docker hay que exportar ambos en su terminal.
- Sin token o con uno inválido: `401`. Usar `MCP_AUTH_TOKEN` en la API, o `API_AUTH_TOKEN` en
  `/mcp`: `403`.
- Swagger UI y `/v3/api-docs` se pueden ver sin token; para ejecutar operaciones, abre
  **Authorize** y pega `API_AUTH_TOKEN`. El chat pide ese mismo token al abrirse.
- `MCP_AUTH_TOKEN` no se escribe en el navegador. Fuera del equipo local usa siempre HTTPS.

```bash
curl -H "Authorization: Bearer ${API_AUTH_TOKEN}" \
  'http://localhost:5000/estudiantes?pagina=0&tamano=5'
```

## Bases de datos en la nube

### Migración de MySQL a YugabyteDB (2026-12-02)

- 10 tablas, **201,409 registros** con sus IDs originales, cargados en una sola transacción.
- Verificación: 158 revisiones, 0 fallas. Comparación fila por fila contra MySQL: la única
  diferencia es intencional (nombre y correo sintéticos originales del estudiante 3).
- Detalle, conversión de tipos y diferencias: [`scripts/yugabyte/README.md`](scripts/yugabyte/README.md).

### Migración de MongoDB local a MongoDB Atlas (2026-12-03)

| Colección | Documentos | Índices | La usa la aplicación |
|---|---:|---:|---|
| `evaluaciones` | 161,383 | 7 | Consulta y registro |
| `historial_academico` | 8,319 | 6 | Consulta |
| `trayectoria_academica` | 10,000 | 6 | No (migrada como parte de los datos) |
| **Total** | **179,702** | **19** | |

- Documentos idénticos byte por byte; validadores (3 de 3) e índices (19 de 19) idénticos.
- Referencias contra YugabyteDB correctas: ningún registro faltante.
- Detalle: [`scripts/atlas/README.md`](scripts/atlas/README.md).

## Pruebas y resultados

### Código integrado, sobre bases temporales (2026-12-03)

| Prueba | Resultado |
|---|---|
| `mcp-server`, perfil `local` (MySQL y MongoDB temporales) | 107/107 |
| `mcp-server`, perfil `cloud` (YugabyteDB y MongoDB temporales, permisos mínimos) | 107/107 |
| `agent` | 30/30 |
| Prueba funcional en cada perfil: tokens, 13 tools y sus esquemas, archivos, PDF y correo a un SMTP simulado | 49/49 |
| Swagger UI con **Authorize** (perfil `cloud` temporal): 16 operaciones GET, y 401 sin autorizar | 16/16 |
| Frontend → `agent` → `mcp-server` en Docker, con el modelo simulado | 14/14 por HTTP y 6/6 en Chrome |

En el perfil `cloud` temporal, `mcp_user` tuvo solo los permisos de
`scripts/yugabyte/permisos_escritura_mcp_user.sql` y, en MongoDB, lectura más inserción en
`evaluaciones`. No se usó el modelo real de Ollama y no se envió ningún correo real.

### Código integrado contra la nube, con escrituras controladas (2026-12-03)

`mcp-server` en el equipo local (solo `127.0.0.1`) con el perfil `cloud`, usando registros de
prueba identificables. Detalle y permisos: [PLAN_ETAPA_D.md](PLAN_ETAPA_D.md).

| Prueba | Resultado |
|---|---|
| REST y `/mcp` sin token y con token incorrecto (401); tokens cruzados (403) | Correcto |
| CRUD de estudiantes, profesores, materias, grupos y programas académicos, con duplicados y bajas rechazadas | Correcto |
| 13 tools MCP (9 de consulta y 4 de escritura), con esquemas iguales a los JSON | Correcto |
| Archivos: subir, listar, descargar (SHA-256 igual), eliminar y rechazos | Correcto |
| Expediente PDF: generar, guardar y descargar | Correcto |
| Correo real por Gmail SMTP con el PDF adjunto (un solo envío, aceptado por el servidor) | Correcto |
| Total de comprobaciones | 127/127 |
| Swagger UI con **Authorize**: 16 operaciones GET, y 401 sin autorizar | 16/16 |
| Datos originales antes y después: 10 tablas (filas y huella) y 3 colecciones (SHA-256) | Idénticos |

No se probó el chat con el modelo real contra la nube.

### Perfil `cloud` contra la nube, solo lectura (2026-12-03)

Se hizo **antes** de integrar los catálogos y los tokens.

| Prueba | Resultado |
|---|---|
| Spring Boot con YugabyteDB (`verify-full`, TLS 1.3) y Atlas (`mongodb+srv`) | Conexión correcta |
| Lista de tools (13, esquemas iguales a los JSON), 9 tools de consulta, 15 GET y 1 PDF | 26/26 |
| Las mismas pruebas con el `mcp-server` en Docker | 26/26 |
| Operaciones GET ejecutadas desde Swagger UI | 11/11 con HTTP 200 |
| Permisos de `mcp_user` en ambas bases | Solo lectura |
| Conteos de tablas y colecciones antes y después | Sin cambios |

Los 15 GET incluyen tres casos que deben responder 404 y dos que comprueban que mayúsculas y
minúsculas no importan. En el primer intento fallaron 9 pruebas porque el permiso del usuario de
Atlas apuntaba a una sola colección inexistente; se corrigió en la consola y se repitió todo.

Las evidencias de ambas rondas se guardan fuera del repositorio porque contienen datos.

## Compilar y probar

```bash
cd mcp-server && ./mvnw clean verify   # requiere las bases del perfil activo (local: MySQL y MongoDB)
cd agent      && ./mvnw clean verify   # no requiere servicios
```

`McpServerApplicationTests` y `OpenApiDocumentacionTest` usan las bases configuradas, solo para
consultar o con llamadas que se rechazan antes de escribir. Las pruebas de integración que
escriben se omiten salvo que se activen contra bases temporales (ver
[Pruebas de integración](#pruebas-de-integración-escriben-datos)). Las pruebas usan los tokens
ficticios de `src/test/resources/config/application.properties`. Ninguna prueba envía correos
reales.

## Estructura de mcp-server (`mx.ipn.mcpserver`)

| Paquete | Contenido |
|---|---|
| `entity` / `document` | Entidades JPA / documentos MongoDB |
| `dao` | `JpaRepository` / `MongoRepository` |
| `dto` | Entrada (con Bean Validation) y salida |
| `service` | Reglas de negocio, transacciones y conversiones |
| `controller` | Endpoints REST |
| `tool` | Las 13 tools MCP; solo delegan en los Services |
| `config` | MCP, MongoDB, OpenAPI, autenticación y funciones de consulta (`FuncionesSqlContributor`) |
| `exception` | Excepciones de negocio y manejo REST |

## API REST y Swagger

### Las cinco entidades con CRUD

| Entidad | Listar y crear | Consultar, actualizar y eliminar |
|---|---|---|
| Estudiante | `GET /estudiantes`, `POST /estudiantes/registrarEstudiante` | `GET /estudiantes/{boleta}`, `PATCH /estudiantes/actualizarEstudiante/{boleta}`, `DELETE /estudiantes/eliminarEstudiante/{boleta}` |
| Profesor | `GET /profesores`, `POST /profesores` | `GET`, `PUT`, `DELETE /profesores/{numeroEmpleado}` |
| Materia | `GET /materias`, `POST /materias` | `GET`, `PUT`, `DELETE /materias/{clave}` |
| Grupo | `GET /grupos`, `POST /grupos` | `GET`, `PUT`, `DELETE /grupos/{claveGrupo}?periodo=AAAA-1` |
| Programa académico | `GET /programas-academicos`, `POST /programas-academicos` | `GET`, `PUT`, `DELETE /programas-academicos/{clave}` |

- Los listados reciben `pagina` (desde 0) y `tamano` (1 a 100, 20 por defecto), ordenan por ID y
  devuelven `content` y los metadatos en `page`.
- Las altas de los cuatro catálogos devuelven `201` y la URL del recurso en `Location`; sus bajas,
  `204`.
- En `PUT` se envían todos los campos del alta y el identificador debe coincidir con la URL,
  incluidas mayúsculas y minúsculas.
- Materia recibe `programaAcademicoId`; el periodo de un grupo tiene formato `AAAA-1` o `AAAA-2`.
- Las claves de los catálogos admiten letras, números, guiones y guiones bajos.
- Duplicados y bajas de registros con dependencias: `409`. Las búsquedas por clave no distinguen
  mayúsculas en ninguna de las dos bases.

### Operaciones y documentación


Los endpoints equivalentes a las tools están en la tabla [Las 13 tools MCP](#las-13-tools-mcp).
Además hay 25 operaciones que no son tools: 18 de listados y catálogos (tabla anterior), 4 de
archivos, 2 de expediente en PDF y 1 de correo (38 operaciones en total). Todas exigen
`API_AUTH_TOKEN`.

| Recurso | URL (ejecución local) |
|---|---|
| Swagger UI | <http://localhost:5000/swagger-ui/index.html> |
| Especificación OpenAPI | <http://localhost:5000/v3/api-docs> |
| MCP (Streamable HTTP) | <http://localhost:5000/mcp> (no aparece en OpenAPI) |

En Docker el puerto de `mcp-server` no se publica.

### Archivos de estudiantes (no son tools MCP)

Módulo REST para guardar PDF, JPG y PNG de un estudiante **dentro de la base relacional** (tabla `archivos`,
contenido en `LONGBLOB` o `BYTEA`). Son opcionales: un estudiante
puede tener cero, uno o varios, y nunca se crean automáticamente.

| Método y ruta | Descripción |
|---|---|
| `POST /estudiantes/{boleta}/archivos` | Sube un archivo (`multipart/form-data`, campo `archivo`). 201 con metadatos |
| `GET /estudiantes/{boleta}/archivos` | Lista solo metadatos (sin contenido) |
| `GET /estudiantes/{boleta}/archivos/{id}/descargar` | Descarga con `Content-Type` y `Content-Disposition: attachment` |
| `DELETE /estudiantes/{boleta}/archivos/{id}` | Elimina el archivo; devuelve sus metadatos |

- Tipos permitidos (por el MIME declarado): `application/pdf`, `image/jpeg`, `image/png`. Vacío o
  tipo no permitido: 400. Más del límite: 413. Estudiante inexistente, o archivo que no es de ese
  estudiante: 404.
- Límite: `archivos.tamano-maximo` (10MB) en `application.properties`. Si lo subes, sube también
  `spring.servlet.multipart.max-request-size`.
- La tabla la crean `scripts/crear_tabla_archivos.sql` (MySQL) y
  `scripts/yugabyte/init_yugabyte.sql` (Hibernate está en `ddl-auto=none` y nunca cambia el
  esquema).
- La FK es `ON DELETE RESTRICT`: un estudiante con archivos no se puede eliminar
  (`DELETE /estudiantes/eliminarEstudiante/{boleta}` responde 409 `ESTUDIANTE_CON_DEPENDENCIAS`);
  primero hay que eliminar sus archivos. Este comportamiento no requirió cambiar `EstudianteService`.
- Pruebas: `ArchivoServiceTest` y `ArchivoControllerTest` corren con `mvn test`.
  `ArchivoIntegracionTest` escribe datos; ver "Pruebas de integración".

### Pruebas de integración (escriben datos)

`ArchivoIntegracionTest`, `ReporteIntegracionTest`, `CorreoIntegracionTest` y
`CatalogosIntegracionTest` solo corren con `ARCHIVOS_IT`, `REPORTES_IT`, `CORREO_IT` y
`CATALOGOS_IT` en `true`, y **se niegan** a usar otra cosa que una base relacional temporal en
`127.0.0.1:15433` (YugabyteDB) o `:13307` (MySQL); la de correo exige además un MongoDB temporal en
`127.0.0.1` distinto del puerto 27017. Usa siempre un MongoDB temporal. Las bases temporales necesitan los datos completos, la tabla
`archivos`, el programa `TST` y los estudiantes `T0001` (correo `@tmp.mx`, sin historial ni
inscripciones), `T0002` y `T0003`.

```bash
export ARCHIVOS_IT=true REPORTES_IT=true CORREO_IT=true CATALOGOS_IT=true

# Perfil local contra temporales
MYSQL_HOST=127.0.0.1 MYSQL_PORT=13307 MYSQL_USER=... MYSQL_PASSWORD=... \
  MONGO_HOST=127.0.0.1 MONGO_PORT=27019 MONGO_USER=... MONGO_PASSWORD=... ./mvnw test

# Perfil cloud contra temporales (las variables sustituyen a las de secretos.properties)
SPRING_PROFILES_ACTIVE=cloud \
  SPRING_DATASOURCE_URL='jdbc:postgresql://127.0.0.1:15433/asistente_mcp?sslmode=disable' \
  YB_USER=mcp_user YB_PASSWORD=... SPRING_MONGODB_PROTOCOL=mongodb SPRING_MONGODB_PORT=27018 \
  ATLAS_HOST=127.0.0.1 ATLAS_USER=... ATLAS_PASSWORD=... ./mvnw test
```

### Expediente académico en PDF (no es tool MCP)

| Método y ruta | Descripción |
|---|---|
| `GET /estudiantes/{boleta}/reporte` | Genera y descarga `expediente_{boleta}.pdf`. No guarda nada |
| `POST /estudiantes/{boleta}/reporte/guardar` | Genera el PDF y lo guarda con el módulo de archivos. 201 con metadatos; cada llamada crea un archivo |

- Diseño en guinda con encabezado "Instituto Politécnico Nacional / Escuela Superior de Cómputo"
  y los logos de IPN y ESCOM (`src/main/resources/reportes/`), con la leyenda de documento sin
  validez oficial en cada página.
- Contenido: datos del estudiante, resumen, historial por periodo, y materias en curso con sus
  evaluaciones. Los periodos en curso se obtienen de las inscripciones `ACTIVA`.
- **Promedio informativo**: promedio simple del último intento de cada materia cerrada del
  historial, incluidas las reprobadas. No es un dato oficial.
- No incluye la trayectoria académica. De las evaluaciones no muestra detalles ni entregables.
- Biblioteca: [OpenPDF](https://github.com/LibrePDF/OpenPDF) 2.0.3 (LGPL 2.1 / MPL 2.0). La fuente
  estándar cubre el español, no otros alfabetos ni emojis.
- Zona horaria de la fecha de generación: `REPORTES_ZONA_HORARIA` (por defecto
  `America/Mexico_City`).
- Para adjuntarlo a un correo: `ReporteService.generarExpediente(boleta)` devuelve nombre, tipo y
  `byte[]` sin guardar nada.
- Pruebas: `ReporteServiceTest`, `ExpedientePdfServiceTest` y `ReporteControllerTest` no usan bases.
  `ReporteIntegracionTest` escribe; ver "Pruebas de integración".

### Correo (Gmail SMTP, no es tool MCP)

- `POST /estudiantes/{boleta}/enviarExpediente`: genera el expediente y lo envía como adjunto al
  correo registrado. **No guarda el archivo.** 200 significa que el servidor SMTP aceptó el mensaje.
- Tras un registro exitoso por **REST** se envía un correo de bienvenida; si falla, el registro se
  conserva y el error queda en el log. El registro por la tool MCP no envía nada.
- Credenciales en `mcp-server/secretos.properties` (excluido de git): `GMAIL_USER` y
  `GMAIL_APP_PASSWORD` (contraseña de aplicación). Reiniciar tras cambiarlo. En Docker llegan con
  `--env-file mcp-server/secretos.properties`.
- Nunca se envía a los dominios de `correo.dominios-bloqueados` (`alumno.mx`, el de los datos de
  ejemplo).
- Errores: 400 `CORREO_DESTINATARIO_INVALIDO`, 404 estudiante, 502 `CORREO_AUTENTICACION` o
  `CORREO_NO_ENVIADO`, 503 `CORREO_NO_CONFIGURADO`.
- Pruebas: el envío se simula y `src/test/resources/config/application.properties` impide usar
  Gmail. `CorreoIntegracionTest` escribe; ver "Pruebas de integración".

### Contrato MCP

Streamable HTTP sin estado en `http://localhost:5000/mcp`.

- El esquema de cada tool está en `src/main/resources/mcp/<nombre>.json`. Si cambia un
  argumento, se actualiza ahí.
- Respuesta: texto JSON. Consulta sin resultado: contenido vacío.
- Regla de negocio incumplida en una escritura: `{"exito": false, "codigo", "mensaje"}`
  (`registrar_estudiante` no incluye `codigo`).
- Argumentos que no cumplen el esquema o error inesperado: `isError: true`, sin SQL ni
  trazas.

Se registran como `SyncToolSpecification` y no con `@McpTool`, porque el esquema generado
por anotaciones marcaba como obligatorios los campos opcionales de las evaluaciones.

Prueba la lista de herramientas con el token del servicio:

```bash
curl -H "Authorization: Bearer ${MCP_AUTH_TOKEN}" \
  -H 'Content-Type: application/json' -H 'Accept: application/json, text/event-stream' \
  -d '{"jsonrpc":"2.0","id":1,"method":"tools/list","params":{}}' http://localhost:5000/mcp
```

## Estructura de agent (`mx.ipn.agent`)

`controller` → `service` (`ChatService`, `OllamaService`, `McpService`), con `validation`
(esquema de decisión y validación de argumentos), `dto`, `config` y `exception`.
El JSON Schema se valida con `com.networknt:json-schema-validator` (incluida en el SDK
MCP), rechazando antes cualquier palabra clave no prevista.

## Comportamientos a tener en cuenta

1. **Identificadores no inventados** (`ToolArgumentValidator`): la boleta en las
   escrituras, los IDs de `registrar_evaluacion` y el `estudianteId` de
   `consultar_historial` / `consultar_evaluaciones` deben aparecer escritos en el
   mensaje; el año de cualquier `periodo`, también. Con el modelo real, ante
   "Elimina a un estudiante" se generó una boleta inventada y esta regla la bloqueó.
   Contrapartida: un ID escrito con palabras ("estudiante tres") pide reenviar los datos.
2. Un `Origin` no permitido recibe 403.
3. Los errores de esquema MCP traen un mensaje descriptivo.
4. Los decimales de `detalles` se devuelven como número.
5. Una decisión con un argumento repetido se rechaza con el mensaje de decisión inválida.

## Despliegue en Azure

Desde el 2026-12-05 está publicado **exclusivamente el `mcp-server`** en Microsoft Azure App
Service. No se publican el frontend, el `agent` ni Ollama.

| Dato | Valor |
|---|---|
| URL | <https://asistentemcp-dbbqepcsazc2akck.chilecentral-01.azurewebsites.net> |
| Swagger UI | <https://asistentemcp-dbbqepcsazc2akck.chilecentral-01.azurewebsites.net/swagger-ui/index.html> |
| Región | Chile Central |
| Plan | F1 (gratuito), Linux, Java 21 (Java SE) |
| Aplicación / grupo de recursos | `asistentemcp` / `rg-asistente-mcp` |
| Pruebas públicas de solo lectura | 16/16 (2026-12-05) |

La API y `/mcp` exigen los tokens propios de Azure, distintos de los locales y fuera del
repositorio. Escritura, archivos y un correo desde Azure: 16/16 el 2026-12-05
(`scripts/azure/probar_escritura.py`; el servidor SMTP aceptó el mensaje).
Procedimiento: [DESPLIEGUE_AZURE.md](DESPLIEGUE_AZURE.md).

Para regenerar la guía en PDF (requiere Google Chrome): `python3 docs/guia/generar.py`.

## Limitaciones conocidas

- La autenticación son dos tokens fijos: no hay usuarios, roles ni caducidad. `API_AUTH_TOKEN`
  permite todas las operaciones REST. Swagger UI y `/v3/api-docs` son visibles sin token.
- No hay endpoints para asignar materias a un grupo: un grupo nuevo queda sin materias. Salones,
  horarios e inscripciones tampoco tienen CRUD.
- La escritura relacional en `cloud` depende de que `mcp_user` tenga los permisos de
  `permisos_escritura_mcp_user.sql` (concedidos el 2026-12-04; retirarlos tras la evaluación).
- Los perfiles `local` y `cloud` no sincronizan sus datos.
- YugabyteDB distingue mayúsculas y acentos; las consultas lo compensan solo en los casos
  descritos en `scripts/yugabyte/README.md`. Los IDs nuevos tendrán saltos.
- Plan gratuito de YugabyteDB: pocas conexiones (`max_connections` 13, compartidas con otro
  proyecto del clúster), pausa por inactividad y sin respaldos.
- Los permisos predeterminados de `PUBLIC` permiten que `mcp_user` se conecte a otras bases del
  mismo clúster; no tiene permisos otorgados en ellas.
- Algunas descripciones y el mensaje de baja de las tools MCP, y los esquemas JSON, aún dicen
  "MySQL".
- En el PDF, una fila de evaluaciones puede quedar separada de su materia al cambiar de página.
- Eliminar un estudiante no borra sus documentos de MongoDB.
- El modelo no siempre decide igual y a veces tarda cerca del límite de 100 s.

## Actividades pendientes

- [x] Integrar la rama `integracion-cloud` en `main`
- [x] Pruebas de escritura controladas en la nube y envío de correo ([resultados](PLAN_ETAPA_D.md))
- [x] Volver a conceder los permisos de escritura de YugabyteDB (2026-12-04; en Atlas el rol
  `insertar_evaluaciones` se conserva)
- [x] Generar tokens nuevos para la aplicación publicada (fuera del repositorio)
- [x] Desplegar el `mcp-server` en Azure App Service F1 y probar la URL pública en solo lectura
- [x] Probar escritura, archivos y correo desde la URL pública (2026-12-05, 16/16)
- [x] Correo de Azure recibido y captura tomada (2026-12-05)
- [x] Pantalla **Reportes** en el frontend para descargar y enviar el expediente en PDF
- [ ] Retirar los permisos de escritura y cambiar el token al terminar la evaluación
- [ ] Probar las 13 consultas con el modelo real
- [ ] Entregables de Moodle (lista en el `README.md` raíz)

## Acentos en los datos de MySQL (histórico, antes de la migración)

Los datos que genera `seed.sql` quedan **doblemente codificados** (`IngenierÃ­a`). No es un fallo de
Java ni de JSON: los bytes guardados son erróneos (`C383C2AD` en vez de `C3AD`). Se ven
"bien" en un cliente configurado en `latin1`. Por
ello, sin la corrección, tampoco se puede buscar por nombre un programa con acentos (usar la
clave).

Corrección (aplicada a la base real el 2026-12-01, con respaldo previo; el script es idempotente):

```bash
set -a; . ../proyectoBackend/poc-mpc/.env; set +a
# respaldo
docker exec -e MYSQL_PWD="$MYSQL_PASSWORD" mcp-mysql mysqldump --no-tablespaces \
  --default-character-set=utf8mb4 -u "$MYSQL_USER" "$MYSQL_DATABASE" > respaldo_escuela.sql
# corrección
docker exec -i -e MYSQL_PWD="$MYSQL_PASSWORD" mcp-mysql mysql \
  -u "$MYSQL_USER" "$MYSQL_DATABASE" < scripts/corregir_acentos.sql
```

Para instalaciones nuevas habría que añadir `SET NAMES utf8mb4;` al inicio de
`db/mysql/seed.sql`.
