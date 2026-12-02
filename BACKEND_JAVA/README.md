# Backend Java del chatbot académico

Servicios `mcp-server` y `agent` en Java 21 + Spring Boot 4.2.0. El frontend y los
scripts de las bases de datos están en `../proyectoBackend/poc-mpc`.

```text
Frontend React (8080) ──/api/──> agent (5062→5000) ──> Ollama qwen3:8b (11434)
                                     │
                                     └─MCP /mcp──> mcp-server (5000) ──> MySQL / MongoDB
```

## Ejecutar todo con Docker

Desde esta carpeta:

```bash
docker compose --env-file ../proyectoBackend/poc-mpc/.env up -d --build
docker compose --env-file ../proyectoBackend/poc-mpc/.env ps
docker compose --env-file ../proyectoBackend/poc-mpc/.env logs -f agent mcp-server
docker compose --env-file ../proyectoBackend/poc-mpc/.env stop
```

- Frontend: <http://localhost:8080>
- Agent: <http://localhost:5062> (`POST /chat`, `GET /test/mcp/tools`)
- El modelo vive en el volumen `mcp_ollama_data`. En una instalación nueva:
  `docker exec mcp-ollama ollama pull qwen3:8b`

El proyecto de Docker se llama `poc-mpc`; los datos se conservan en sus volúmenes.

**No uses `docker compose down -v`**: borra las bases de datos.

## Desarrollo local

```bash
# 1. Bases de datos y Ollama
docker start mcp-mysql mcp-mongodb mcp-ollama

# 2. MCP Server (puerto 5000)
cd mcp-server && ./mvnw spring-boot:run

# 3. Agent (puerto 5062), en otra terminal
cd agent && ./mvnw spring-boot:run

# 4. Frontend con Vite (puerto 5173), opcional
cd ../proyectoBackend/poc-mpc/frontend && npm ci && npm run dev
```

El `mcp-server` lee las credenciales de variables de entorno o de
`../../proyectoBackend/poc-mpc/.env` (relativo a la carpeta `mcp-server`; un archivo
`mcp-server/.env` tiene prioridad sobre el primero). En IntelliJ, el *Working directory* de la
configuración de ejecución debe ser la carpeta `mcp-server`.

Swagger UI queda en <http://localhost:5000/swagger-ui/index.html>. Para que solo sea accesible
desde el equipo (los endpoints no tienen autenticación): `SERVER_ADDRESS=127.0.0.1
./mvnw spring-boot:run`. Las credenciales de correo se leen de `mcp-server/secretos.properties`
(ver la sección de correo).

Para el agent se pueden cambiar `MCP_SERVER_URL`, `OLLAMA_BASE_URL`, `OLLAMA_MODEL`,
`CORS_ALLOWED_ORIGINS` y `SERVER_PORT`.

## Compilar y probar

```bash
cd mcp-server && ./mvnw clean verify   # requiere MySQL y MongoDB encendidos
cd agent      && ./mvnw clean verify   # no requiere servicios
```

`McpServerApplicationTests` y `OpenApiDocumentacionTest` usan las bases configuradas, solo para
consultar o con llamadas que se rechazan antes de escribir. Las pruebas de integración que
escriben (`ArchivoIntegracionTest`, `ReporteIntegracionTest`, `CorreoIntegracionTest`) se omiten
salvo que se activen contra bases temporales. Ninguna prueba envía correos reales.

## Estructura de mcp-server (`mx.ipn.mcpserver`)

| Paquete | Contenido |
|---|---|
| `entity` / `document` | Entidades JPA (MySQL) / documentos MongoDB |
| `dao` | `JpaRepository` / `MongoRepository` |
| `dto` | Entrada (con Bean Validation) y salida |
| `service` | Reglas de negocio, transacciones y conversiones |
| `controller` | Endpoints REST de prueba |
| `tool` | Las 13 tools MCP; solo delegan en los Services |
| `config` | MCP, MongoDB y OpenAPI |
| `exception` | Excepciones de negocio y manejo REST |

### Endpoints REST de prueba

| Método y ruta | Tool equivalente |
|---|---|
| `GET /estudiantes/{boleta}` | `consultar_estudiante` |
| `POST /estudiantes/registrarEstudiante` | `registrar_estudiante` |
| `PATCH /estudiantes/actualizarEstudiante/{boleta}` | `actualizar_estudiante` |
| `DELETE /estudiantes/eliminarEstudiante/{boleta}` | `eliminar_estudiante` |
| `GET /historial/{estudianteId}` | `consultar_historial` |
| `GET /expedientes/{boleta}` | `consultar_expediente` |
| `GET /profesores/{numeroEmpleado}` | `consultar_profesor` |
| `GET /materias/{clave}` | `consultar_materia` |
| `GET /grupos/{claveGrupo}?periodo=` | `consultar_grupo` |
| `GET /horarios/{boleta}?periodo=` | `consultar_horario_estudiante` |
| `GET /evaluaciones/{estudianteId}?periodo=` | `consultar_evaluaciones` |
| `GET /cargaAcademica/{boleta}?periodo=` | `consultar_carga_academica` |
| `POST /evaluaciones/registrarEvaluacion` | `registrar_evaluacion` |

Estos endpoints no tienen autenticación. En Docker el puerto de `mcp-server` no se publica.

### Archivos de estudiantes (no son tools MCP)

Módulo REST para guardar PDF, JPG y PNG de un estudiante **dentro de MySQL** (tabla `archivos`,
contenido en `LONGBLOB`; en PostgreSQL/YugabyteDB sería `BYTEA`). Son opcionales: un estudiante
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
- **Requiere crear la tabla** con `scripts/crear_tabla_archivos.sql` (no modifica tablas existentes;
  Hibernate está en `ddl-auto=none` y nunca cambia el esquema). Sin la tabla solo fallan estos
  4 endpoints. Pasos (haz un respaldo antes con `mysqldump`, como en la sección de acentos):

  ```bash
  set -a; . ../proyectoBackend/poc-mpc/.env; set +a
  docker exec -i -e MYSQL_PWD="$MYSQL_PASSWORD" mcp-mysql mysql \
    -u "$MYSQL_USER" "$MYSQL_DATABASE" < scripts/crear_tabla_archivos.sql
  ```
- La FK es `ON DELETE RESTRICT`: un estudiante con archivos no se puede eliminar
  (`DELETE /estudiantes/eliminarEstudiante/{boleta}` responde 409 `ESTUDIANTE_CON_DEPENDENCIAS`);
  primero hay que eliminar sus archivos. Este comportamiento no requirió cambiar `EstudianteService`.
- Pruebas: `ArchivoServiceTest` y `ArchivoControllerTest` corren con `mvn test`.
  `ArchivoIntegracionTest` escribe datos, por lo que solo corre con `ARCHIVOS_IT=true` y contra un
  MySQL **temporal** en el puerto 3317 (se niega a usar el 3307, el de la base real). Necesita el
  `init.sql`, `scripts/crear_tabla_archivos.sql`, el programa `TST` y los estudiantes `T0001`,
  `T0002` y `T0003`:

  ```bash
  ARCHIVOS_IT=true MYSQL_PORT=3317 MYSQL_USER=... MYSQL_PASSWORD=... MYSQL_DATABASE=escuela \
    ./mvnw test -Dtest=ArchivoIntegracionTest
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
  `ReporteIntegracionTest` escribe, por lo que solo corre con `REPORTES_IT=true` contra un MySQL
  **temporal** (puerto 3317) y un MongoDB **temporal** (otro puerto que no sea 27017), cargados con
  `init.sql`, `seed.sql`, `scripts/corregir_acentos.sql`, `scripts/crear_tabla_archivos.sql`,
  `init.js`, `seed.js` y un estudiante `T0001` sin historial ni inscripciones:

  ```bash
  REPORTES_IT=true MYSQL_PORT=3317 MYSQL_USER=... MYSQL_PASSWORD=... MYSQL_DATABASE=escuela \
    MONGO_PORT=27018 MONGO_USER=... MONGO_PASSWORD=... MONGO_DATABASE=escuela \
    ./mvnw test -Dtest=ReporteIntegracionTest
  ```

### Correo (Gmail SMTP, no es tool MCP)

- `POST /estudiantes/{boleta}/enviarExpediente`: genera el expediente y lo envía como adjunto al
  correo registrado. **No guarda el archivo.** 200 significa que el servidor SMTP aceptó el mensaje.
- Tras un registro exitoso por **REST** se envía un correo de bienvenida; si falla, el registro se
  conserva y el error queda en el log. El registro por la tool MCP no envía nada.
- Credenciales en `mcp-server/secretos.properties` (excluido de git): `GMAIL_USER` y
  `GMAIL_APP_PASSWORD` (contraseña de aplicación). Reiniciar tras cambiarlo. En Docker no se
  configuran, así que ahí no se envían correos.
- Nunca se envía a los dominios de `correo.dominios-bloqueados` (`alumno.mx`, el de los datos de
  ejemplo).
- Errores: 400 `CORREO_DESTINATARIO_INVALIDO`, 404 estudiante, 502 `CORREO_AUTENTICACION` o
  `CORREO_NO_ENVIADO`, 503 `CORREO_NO_CONFIGURADO`.
- Pruebas: el envío se simula y `src/test/resources/config/application.properties` impide usar
  Gmail. `CorreoIntegracionTest` escribe, por lo que solo corre con `CORREO_IT=true` contra bases
  temporales (como `ReporteIntegracionTest`, más el programa `TST` y el estudiante `T0001`).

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

Prueba con MCP Inspector:

```bash
npx @modelcontextprotocol/inspector --cli http://localhost:5000/mcp --transport http --method tools/list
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

## Acentos en los datos de MySQL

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
