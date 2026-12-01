# Migración del chatbot académico (.NET → Java)

Estado al 2026-11-29. Arquitectura, ejecución, endpoints y diferencias con .NET están en
`BACKEND_JAVA/README.md`; aquí solo va lo necesario para continuar.

## Reglas

- Escribir solo en `BACKEND_JAVA/`. `proyectoBackend/` es el original y se usa para análisis.
  (Su `CLAUDE.md` pide confirmar antes de cualquier cambio dentro de ese proyecto.)
- Arquitectura por capas: DAO con `JpaRepository`/`MongoRepository`, DTO como clases (no
  records), conversiones dentro del Service, sin capa Mapper ni `ServiceImpl`.
- No modificar datos ni esquemas de las bases sin autorización. Nunca `docker compose down -v`.
- Pruebas de escritura solo en bases temporales (otros contenedores y puertos).
- No instalar dependencias sin una razón técnica.

## Estado

- `mcp-server` (13 tools) y `agent` completos; compilan y corren con Docker Compose.
- Última ejecución: JUnit `mcp-server` 18/18 y `agent` 29/29.
- Al cerrar la sesión: MySQL y MongoDB encendidos; Ollama, frontend, agent y mcp-server
  detenidos.
- `BACKEND_JAVA` no es un repositorio git.

```bash
cd BACKEND_JAVA
docker compose --env-file ../proyectoBackend/poc-mpc/.env up -d --build
```

## Pendiente

### 1. Acentos en MySQL (requiere autorización; preguntado, sin respuesta)

- [ ] Los datos sembrados están doblemente codificados (`C383C2AD` en vez de `C3AD`). El .NET
  muestra lo mismo; Java guarda y lee UTF-8 correctamente. Por esto no se encuentran por
  nombre los programas con acentos (por clave sí).
- [ ] Si se autoriza: respaldar con `mysqldump` y aplicar
  `BACKEND_JAVA/scripts/corregir_acentos.sql` (comandos en el README). El script se probó solo
  en una base temporal.
- [ ] Para instalaciones nuevas faltaría `SET NAMES utf8mb4;` al inicio de
  `db/mysql/seed.sql`. Está en `proyectoBackend/`, así que también requiere permiso.

### 2. Pruebas por repetir o completar

- [ ] Repetir las 13 consultas con el modelo real a través de `http://localhost:8080/api/chat`.
  Se corrieron (12/13) antes de ampliar la protección de identificadores en
  `ToolArgumentValidator`.
- [ ] Probar con el modelo real "Consulta las evaluaciones detalladas del estudiante con ID
  interno 3" (sin periodo). El modelo inventó `2026-1`; la regla del año del periodo se agregó
  después y ese caso solo está cubierto por pruebas JUnit equivalentes. Se espera que no
  ejecute la tool.
- [ ] Repetir la comparación del Agent contra el .NET con Ollama simulado (53/53 peticiones
  idénticas y 54/58 respuestas), hecha antes de ampliar esa protección.
- [ ] Probar la interfaz en un navegador; solo se verificó por HTTP a través de nginx.
- [ ] El timeout de Ollama (100 s) solo está cubierto con una excepción simulada.

Los scripts de comparación contra .NET se escribieron en el scratchpad temporal de la sesión
(`/tmp/claude-1000/-home-kenya-Documentos-JavaProyectoFInal/7cf2d1c0-3734-4fb4-bf5b-c577c49765a3/scratchpad/`)
y pueden haber desaparecido; habría que recrearlos. Como referencia .NET sirven las imágenes
`poc-mpc-mcp-server` y `poc-mpc-agent`.

### 3. Decisiones abiertas

- [ ] `BACKEND_JAVA_respaldo_original.tar.gz` contiene el `application.properties` anterior
  con contraseñas en texto plano: decidir si se conserva o se borra.
- [ ] Protección de identificadores (diferencia con .NET): un ID escrito con palabras
  ("estudiante tres") obliga a reenviar la solicitud. Confirmar que se quiere así.

## Observaciones (sin tarea asignada)

- El modelo no siempre decide igual: una vez pidió el ID del estudiante aunque el mensaje decía
  "estudiante 3". No ejecutó ninguna tool.
- Con el MCP Server caído, `GET /test/mcp/tools` del agent responde 500 y deja la traza en el
  log; `POST /chat` responde con un mensaje controlado.
- Los endpoints REST de prueba de `mcp-server` no tienen autenticación; en Docker su puerto no
  se publica.
