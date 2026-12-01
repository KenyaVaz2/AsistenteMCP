# Backend Java del chatbot académico

Migración a Java 21 + Spring Boot 4.2.0 de los servicios `MCP.Server` y `Agent` de
`../proyectoBackend/poc-mpc`. El frontend, las bases de datos y Ollama no cambian.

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

Usa el mismo nombre de proyecto (`poc-mpc`) que el compose original: reemplaza sus
contenedores y conserva los volúmenes. Para volver a la versión .NET, ejecuta
`docker compose up -d --build` en `../proyectoBackend/poc-mpc`.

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

Para el agent se pueden cambiar `MCP_SERVER_URL`, `OLLAMA_BASE_URL`, `OLLAMA_MODEL`,
`CORS_ALLOWED_ORIGINS` y `SERVER_PORT`.

## Compilar y probar

```bash
cd mcp-server && ./mvnw clean verify   # requiere MySQL y MongoDB encendidos
cd agent      && ./mvnw clean verify   # no requiere servicios
```

Las pruebas de `mcp-server` incluyen 4 de integración que solo consultan, o hacen
llamadas que se rechazan antes de escribir.

## Estructura de mcp-server (`mx.ipn.mcpserver`)

| Paquete | Contenido |
|---|---|
| `entity` / `document` | Entidades JPA (MySQL) / documentos MongoDB |
| `dao` | `JpaRepository` / `MongoRepository` |
| `dto` | Entrada (con Bean Validation) y salida |
| `service` | Reglas de negocio, transacciones y conversiones |
| `controller` | Endpoints REST de prueba |
| `tool` | Las 13 tools MCP; solo delegan en los Services |
| `config` | MCP y MongoDB |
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

### Contrato MCP

Streamable HTTP sin estado en `http://localhost:5000/mcp`.

- El esquema de cada tool está en `src/main/resources/mcp/<nombre>.json`, copiado del
  servidor .NET. Si cambia un argumento, se actualiza ahí.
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

## Diferencias intencionales respecto a .NET

1. **Identificadores no inventados** (`ToolArgumentValidator`): la boleta en las
   escrituras, los IDs de `registrar_evaluacion` y el `estudianteId` de
   `consultar_historial` / `consultar_evaluaciones` deben aparecer escritos en el
   mensaje; el año de cualquier `periodo`, también. Con el modelo real, ante
   "Elimina a un estudiante" se generó una boleta inventada y esta regla la bloqueó.
   Contrapartida: un ID escrito con palabras ("estudiante tres") pide reenviar los datos.
2. Un `Origin` no permitido recibe 403 (antes se respondía sin cabecera CORS).
3. Los errores de esquema MCP traen un mensaje descriptivo en lugar del genérico.
4. Los decimales de `detalles` se devuelven como número, no como `{"$numberDecimal"}`.
5. Una decisión con un argumento repetido se rechaza con el mensaje de decisión inválida.

## Pendiente: acentos en los datos de MySQL

Los datos sembrados están **doblemente codificados** (`IngenierÃ­a`). No es un fallo de
Java ni de JSON: los bytes guardados son erróneos (`C383C2AD` en vez de `C3AD`). Se ven
"bien" en un cliente configurado en `latin1`. El backend .NET devuelve lo mismo, y por
ello tampoco se puede buscar por nombre un programa con acentos (usar la clave).

Corrección opcional (modifica datos; probada en una copia, no aplicada a tu base):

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
