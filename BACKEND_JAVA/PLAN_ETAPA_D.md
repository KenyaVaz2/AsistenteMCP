# Etapa D: pruebas de escritura controladas en la nube

**Ejecutada el 2026-12-03** desde la rama `integracion-cloud`, con autorización.

## Resultado

- 127/127 comprobaciones (fases A a H de la sección 3, envío de correo y bajas finales) y 16/16
  operaciones GET en Swagger UI, más 401 sin autorizar.
- Permisos concedidos: los de la sección 1, sin secuencias. En Atlas, rol propio con `insert` solo
  en `escuela.evaluaciones`.
- Un solo correo real con el PDF adjunto, aceptado por Gmail SMTP. No se hizo la prueba opcional F4.
- Limpieza: estudiantes, catálogos y archivos de prueba eliminados por la API; 2 evaluaciones de
  prueba borradas en Atlas con el administrador; permisos de escritura de YugabyteDB retirados.
- Datos originales: 10 tablas (filas, ID máximo y huella) y 3 colecciones (SHA-256) idénticos.
- Después se decidió conservar el rol `insertar_evaluaciones` asignado en Atlas para el despliegue.
- No se aplicaron los cambios opcionales sobre `PUBLIC` ni el límite de conexiones.

Lo que sigue es el plan con el que se ejecutó.

## 0. Antes de empezar

- La integración debe estar autorizada y en `main`.
- En `mcp-server/secretos.properties`: `API_AUTH_TOKEN` y `MCP_AUTH_TOKEN`, dos valores distintos
  (`openssl rand -hex 32`). El archivo sigue con permisos `600` y fuera de git.
- `mcp_user` en ambas bases; el administrador solo para conceder, retirar y limpiar.
- Gmail vacío (`GMAIL_USER= GMAIL_APP_PASSWORD=`) en todas las fases menos la F.
- IP actual permitida en las consolas de YugabyteDB Aeon y Atlas.
- `mcp-server` en el equipo local con `SERVER_ADDRESS=127.0.0.1`; no se despliega nada.

## 1. Permisos mínimos

### YugabyteDB (`asistente_mcp`, usuario `mcp_user`)

[`scripts/yugabyte/permisos_escritura_mcp_user.sql`](scripts/yugabyte/permisos_escritura_mcp_user.sql),
ejecutado como `admin`:

| Tabla | Permisos | Lo usa |
|---|---|---|
| `estudiantes` | `INSERT, UPDATE, DELETE` | REST y 3 tools de estudiante |
| `profesores`, `materias`, `grupos`, `programas_academicos` | `INSERT, UPDATE, DELETE` | CRUD REST de catálogos |
| `archivos` | `INSERT, DELETE` | Subir, guardar el PDF y borrar |

`UPDATE` también es necesario para el bloqueo `SELECT ... FOR UPDATE`. **No se conceden permisos
sobre secuencias**: en la base temporal, con exactamente estos permisos, pasaron la suite completa
y las pruebas funcionales. `salones`, `horarios`, `inscripciones` y `grupos_materia` siguen en solo
lectura.

Si se prefiere avanzar por partes, se concede primero `estudiantes` y `archivos` (fases B a G) y
después los cuatro catálogos (fase H).

Retiro al terminar:

```sql
REVOKE INSERT, UPDATE, DELETE ON estudiantes, profesores, materias, grupos, programas_academicos FROM mcp_user;
REVOKE INSERT, DELETE ON archivos FROM mcp_user;
```

### MongoDB Atlas (base `escuela`)

La aplicación solo **inserta** en `evaluaciones`. Los catálogos nuevos no usan MongoDB.

- Mínimo: conservar `read` sobre `escuela` y añadir un rol personalizado con la acción `insert`
  sobre `escuela.evaluaciones`. Este conjunto se probó en un MongoDB temporal. Falta confirmar en
  la consola que el plan gratuito permite el rol.
- Alternativa: privilegio `readWrite` sobre la base `escuela`, colección `evaluaciones` (más
  amplio: permite actualizar y borrar en esa colección).
- Retiro: quitar el rol o privilegio añadido.

### `PUBLIC` en YugabyteDB (revisado en solo lectura)

| Base | Permisos de `PUBLIC` |
|---|---|
| `asistente_mcp` | `CONNECT`, `TEMPORARY` |
| `gestion_eventos_7cm2`, `system_platform` | predeterminados (`CONNECT`, `TEMPORARY`) |
| `postgres`, `yugabyte` | `CONNECT`, `TEMPORARY` |

`mcp_user` no tiene permisos otorgados fuera de `asistente_mcp` (catálogo `pg_shdepend`).

- Cambios que **no tocan** otras bases (opcionales):

  ```sql
  REVOKE TEMPORARY ON DATABASE asistente_mcp FROM PUBLIC;   -- retiro: GRANT TEMPORARY ... TO PUBLIC
  ALTER ROLE mcp_user CONNECTION LIMIT 6;                   -- hoy 10, de 13 conexiones del cluster
  ```

- **No es posible** impedir que `mcp_user` se conecte a `gestion_eventos_7cm2` sin cambiar los
  permisos de esa base: lo concedido a `PUBLIC` no se puede negar a un solo rol. Se deja igual y
  se documenta.

## 2. Registros de prueba

Solo se crean, modifican y borran estos registros. **Ningún registro original se modifica ni se
intenta borrar**: las bajas rechazadas por dependencias se prueban con registros de prueba.

| | Estudiante A (REST) | Estudiante B (tool MCP) |
|---|---|---|
| boleta | `PRUEBAD001` | `PRUEBAD002` |
| nombre | `PRUEBA ETAPA D Alfa` | `PRUEBA ETAPA D Beta` |
| correo | `prueba.d1@alumno.mx` | `prueba.d2@alumno.mx` |
| teléfono | `000000D001` | `000000D002` |
| programa | `ISC` | `ISC` |

| Catálogo | Identificador | Datos |
|---|---|---|
| Programa académico | `PRUEBAD-PRG` | nombre `PRUEBA ETAPA D Programa`, 100 créditos |
| Materia | `PRUEBAD-MAT` | nombre `PRUEBA ETAPA D Materia`, 1 crédito, semestre 1, programa `PRUEBAD-PRG` |
| Profesor | `PRUEBAD-EMP` | nombre `PRUEBA ETAPA D Profesor`, `prueba.profesor@alumno.mx`, teléfono `000000D101` |
| Grupo | `PRUEBAD-GRP`, periodo `2026-2` | semestre 1 |

- Antes de crear nada se comprueba en solo lectura que ninguna de estas boletas, claves, correos o
  teléfonos existe. Las boletas y teléfonos de estudiantes ya se comprobaron en la etapa C; los
  identificadores de catálogos, todavía no.
- `alumno.mx` está bloqueado para envíos, así que un alta no puede mandar correo por accidente.
- Evaluación (una para A por REST y otra para B por tool): `grupoMateriaId` 25, `materiaId` 9,
  `grupoId` 7, `profesorId` 43, `periodo` `2026-2`, `intento` 1, un componente `OTRO` llamado
  `PRUEBA ETAPA D`, calificación 10.
- Archivos: un PDF y un PNG pequeños llamados `prueba_etapa_d.*`, un `.txt` y un PDF de más de
  10 MB (los dos últimos deben rechazarse).

## 3. Pruebas y resultados esperados

Todas las llamadas REST llevan `API_AUTH_TOKEN`; las de `/mcp`, `MCP_AUTH_TOKEN`.

| # | Prueba | Esperado |
|---|---|---|
| A1 | Antes de escribir: conteos, huella de las filas originales (solo lectura), `dbHash` de Atlas e identificadores libres | Guardados |
| A2 | REST y `/mcp` sin token y con token inválido | 401 |
| A3 | Token MCP en la API; token académico en `/mcp` | 403 |
| B1 | `POST /estudiantes/registrarEstudiante` (A) | 201 |
| B2 | Repetir B1 | 409 `BOLETA_DUPLICADA` |
| B3 | Alta `PRUEBAD003` con el teléfono de A | 409 `TELEFONO_DUPLICADO`; no se crea |
| B4 | `PATCH` de A (nombre) y `GET` | 200 y cambio visible |
| B5 | `PATCH` de A sin campos | 400 `SIN_CAMPOS` |
| C1 | Tool `registrar_estudiante` (B) | `exito: true` |
| C2 | Tool `actualizar_estudiante` (B, nombre) | `exito: true` |
| C3 | Tool `registrar_evaluacion` (B) | `exito: true` |
| C4 | Repetir C3 | `exito: false`, `DUPLICADO` |
| C5 | `POST /evaluaciones/registrarEvaluacion` (A) | 201 |
| D1 | Subir PDF y PNG a A | 201 cada uno |
| D2 | Subir `.txt` / archivo de más de 10 MB | 400 `TIPO_NO_PERMITIDO` / 413 |
| D3 | Listar y descargar | 200; mismo SHA-256 que el original |
| D4 | `DELETE` de A mientras tiene archivos | 409 `ESTUDIANTE_CON_DEPENDENCIAS` |
| D5 | Borrar un archivo y volver a descargarlo | 200 y después 404 |
| E1 | `GET /estudiantes/PRUEBAD001/reporte` | 200, PDF |
| E2 | `POST …/reporte/guardar`, listar y descargar | 201 y PDF íntegro |
| F1 | `POST …/enviarExpediente` con el correo `alumno.mx` | 400 `CORREO_DESTINATARIO_INVALIDO` |
| F2 | Cambiar el correo de A a una dirección que tú elijas y enviar | 200; llega **un** correo con el PDF |
| F3 | Restaurar el correo de A | 200 |
| F4 | Opcional: alta REST de `PRUEBAD003` con tu dirección | 201 y correo de bienvenida |
| G1 | Las 9 tools de consulta, más `consultar_evaluaciones` de B | Correctas |
| G2 | Tool `eliminar_estudiante` (B) | `exito: true`; `consultar_estudiante` vacío |
| H1 | `POST` del programa, la materia, el profesor y el grupo de prueba | 201 con `Location` |
| H2 | Repetir cada alta con el identificador en minúsculas | 409 |
| H3 | `GET` de cada uno en minúsculas y listados paginados | 200 |
| H4 | `PUT` de cada uno | 200 y cambio visible |
| H5 | `PUT` con un identificador distinto al de la URL | 400 `IDENTIFICADOR_INMUTABLE` |
| H6 | `DELETE` del programa mientras tiene la materia | 409 `PROGRAMA_ACADEMICO_CON_DEPENDENCIAS` |
| H7 | `DELETE` de grupo, profesor, materia y programa, en ese orden | 204 y después 404 |

Con C1, C2, C3 y G2 quedan probadas las 4 tools de escritura; con G1, las 13. Con B, G2 y H, el
CRUD de las cinco entidades. Las bajas rechazadas de grupo, profesor y materia con dependencias no
se prueban en la nube (exigirían apuntar a registros originales o permisos sobre
`grupos_materia`); ya están probadas en las bases temporales.

## 4. Limpieza

1. Borrar por la API los archivos de A y después A (`DELETE`, 200). Borrar `PRUEBAD003` si se creó
   y cualquier catálogo de prueba que quede.
2. Atlas: el usuario de la aplicación no puede borrar. Con el administrador, filtrar por los dos
   `estudiante_id` de prueba y `evaluaciones.nombre = "PRUEBA ETAPA D"`; contar (debe dar 2),
   borrar y contar de nuevo (0). **Requiere autorización expresa.**
3. Retirar los permisos de escritura de ambas bases.
4. Comprobar que conteos, huella y `dbHash` son iguales a los de A1.

Lo que no se puede deshacer: los valores consumidos de las columnas `IDENTITY` (habrá saltos),
las bitácoras de los servicios y los correos ya enviados. YugabyteDB gratuito no tiene respaldos;
los datos originales se pueden regenerar con el respaldo local y `seed_yugabyte.sql`.

## 5. Evidencias

En la carpeta de evidencias fuera del repositorio: petición y respuesta de cada paso (**sin la
cabecera `Authorization`**), huellas antes y después, log de la aplicación, capturas de Swagger
(sin que se vea el token en el `curl` que muestra) y captura del correo recibido (la tomas tú).

## 6. Protección de la API publicada

Queda resuelta por los tokens Bearer ya integrados. Al preparar el despliegue:

- Definir `API_AUTH_TOKEN` y `MCP_AUTH_TOKEN` en la configuración de App Service, con valores
  nuevos, distintos de los de desarrollo. No van en el repositorio ni en la imagen.
- Activar *HTTPS Only*: el token viaja en cada petición.
- Saber qué protege y qué no: `API_AUTH_TOKEN` permite todo, incluidas las bajas y el envío de
  correo; no hay usuarios, roles ni caducidad. `/mcp` queda en internet protegido solo por
  `MCP_AUTH_TOKEN`. Swagger UI y `/v3/api-docs` son visibles sin token.
- La lista de entregables pide usuario y contraseña de prueba si hay autenticación: aquí se
  entregaría `API_AUTH_TOKEN`. **Conviene confirmarlo con el docente.** Cambiar el token al
  terminar la evaluación.
- Opcional y sin código: además, restringir por IP en App Service (falta confirmar en el portal
  que F1 lo admite).
