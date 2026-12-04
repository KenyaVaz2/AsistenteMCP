# Plan de la etapa D: pruebas de escritura controladas en la nube

Preparado el 2026-12-03. **Nada de este plan se ha ejecutado**: no se han concedido permisos ni
se ha escrito en ninguna base. Requiere autorización.

Alcance: código local con la etapa C. Si antes se integra el commit `892c2b0` (autenticación y
catálogos), hay que ampliar permisos y pruebas (ver el final).

## 1. Permisos mínimos

### YugabyteDB (`asistente_mcp`, usuario `mcp_user`)

```sql
GRANT INSERT, UPDATE, DELETE ON estudiantes TO mcp_user;  -- UPDATE tambien para SELECT ... FOR UPDATE
GRANT INSERT, DELETE ON archivos TO mcp_user;
```

Secuencias `estudiantes_id_seq` y `archivos_id_seq`: las columnas son `IDENTITY` y en la prueba
temporal se insertó sin permiso sobre ellas, así que **no se conceden de entrada**. Solo si una
inserción falla por permiso:

```sql
GRANT USAGE ON SEQUENCE estudiantes_id_seq, archivos_id_seq TO mcp_user;
```

`permisos_escritura_mcp_user.sql` incluye ya ese `USAGE`; es la alternativa si se prefiere el
script probado en la suite 100/100.

Retiro al terminar:

```sql
REVOKE INSERT, UPDATE, DELETE ON estudiantes FROM mcp_user;
REVOKE INSERT, DELETE ON archivos FROM mcp_user;
REVOKE USAGE ON SEQUENCE estudiantes_id_seq, archivos_id_seq FROM mcp_user;
```

### MongoDB Atlas (base `escuela`)

La aplicación solo **inserta** en `evaluaciones`. `historial_academico` solo se lee y
`trayectoria_academica` no se usa.

- Mínimo: conservar `read` sobre `escuela` y añadir un rol personalizado con la acción `insert`
  sobre `escuela.evaluaciones`. Falta confirmar en la consola que el plan gratuito lo permite.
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
  se documenta. No se revisaron sus tablas; su responsable puede comprobar, en solo lectura,
  `SELECT * FROM information_schema.role_table_grants WHERE grantee = 'PUBLIC'
  AND table_schema NOT IN ('pg_catalog','information_schema');`

## 2. Registros de prueba

Comprobado en solo lectura: no existen boletas `PRUEBAD…` ni teléfonos `000000D…`.

| | Estudiante A (REST) | Estudiante B (tool MCP) |
|---|---|---|
| boleta | `PRUEBAD001` | `PRUEBAD002` |
| nombre | `PRUEBA ETAPA D Alfa` | `PRUEBA ETAPA D Beta` |
| correo | `prueba.d1@alumno.mx` | `prueba.d2@alumno.mx` |
| teléfono | `000000D001` | `000000D002` |
| programa | `ISC` | `ISC` |

- `alumno.mx` está bloqueado para envíos, así que un alta no puede mandar correo por accidente.
- Evaluación (una para A por REST y otra para B por tool): `grupoMateriaId` 25, `materiaId` 9,
  `grupoId` 7, `profesorId` 43, `periodo` `2026-2`, `intento` 1, un componente `OTRO` llamado
  `PRUEBA ETAPA D`, calificación 10.
- Archivos: un PDF y un PNG pequeños llamados `prueba_etapa_d.*`, un `.txt` y un PDF de más de
  10 MB (los dos últimos deben rechazarse).
- No se modifica ni se borra ningún registro original.

## 3. Pruebas y resultados esperados

Gmail permanece vacío en todos los pasos excepto en la fase F.

| # | Prueba | Esperado |
|---|---|---|
| A1 | Antes de escribir: conteos, huella de las filas originales (solo lectura) y `dbHash` de Atlas | Guardados |
| B1 | `POST /estudiantes/registrarEstudiante` (A) | 201 |
| B2 | Repetir B1 | 409 `BOLETA_DUPLICADA` |
| B3 | Alta `PRUEBAD003` con el teléfono de A | 409 `TELEFONO_DUPLICADO`; no se crea |
| B4 | `PATCH` de A (nombre) y `GET` | 200 y cambio visible |
| B5 | `PATCH` de A sin campos | 400 `SIN_CAMPOS` |
| C1 | Tool `registrar_estudiante` (B) | `exito: true` |
| C2 | Tool `actualizar_estudiante` (B, nombre) | `exito: true` |
| C3 | Tool `registrar_evaluacion` (B) | Devuelve el documento |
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

Con C1, C2, C3 y G2 quedan probadas las 4 tools de escritura; con G1, las 13.

## 4. Limpieza

1. Borrar por la API los archivos de A y después A (`DELETE`, 200). Borrar `PRUEBAD003` si se creó.
2. Atlas: el usuario de la aplicación no puede borrar. Con el administrador, filtrar por los dos
   `estudiante_id` de prueba y `evaluaciones.nombre = "PRUEBA ETAPA D"`; contar (debe dar 2),
   borrar y contar de nuevo (0). **Requiere autorización expresa.**
3. Retirar los permisos de escritura de ambas bases.
4. Comprobar que conteos, huella y `dbHash` son iguales a los de A1.

Lo que no se puede deshacer: los valores consumidos de las columnas `IDENTITY` (habrá saltos),
las bitácoras de los servicios y los correos ya enviados. YugabyteDB gratuito no tiene respaldos;
los datos originales se pueden regenerar con el respaldo local y `seed_yugabyte.sql`.

## 5. Evidencias

En la carpeta de evidencias fuera del repositorio: petición y respuesta de cada paso, huellas
antes y después, log de la aplicación, capturas de Swagger y captura del correo recibido (la tomas
tú).

## 6. Protección de la API publicada

| Opción | Código | Ventaja | Límite |
|---|---|---|---|
| Token Bearer del commit `892c2b0` | Ya escrito | Sin login ni JWT; protege REST y `/mcp`; botón *Authorize* en Swagger | Hay que integrarlo y probarlo |
| Restricción de acceso por IP de App Service | Ninguno | Sin cambios en la aplicación | Falta confirmar en el portal que F1 la admite; tu IP y la del docente cambian |

## 7. Si se integra el commit `892c2b0`

- Conflictos con los cambios locales: `README.md`, `BACKEND_JAVA/README.md` y
  `GrupoDAO`, `MateriaDAO`, `ProfesorDAO`, `ProgramaAcademicoDAO`.
- Sus consultas nuevas comparan texto tal cual; en YugabyteDB distinguirían mayúsculas. Habría
  que usar `sin_mayusculas`.
- Altas, cambios y bajas de profesores, materias, grupos y programas requerirían más permisos de
  escritura y más casos de prueba, a definir al revisar sus servicios.
- Habría que definir `API_AUTH_TOKEN` y `MCP_AUTH_TOKEN` y repetir la suite en bases temporales.
