# Migración de MongoDB local a MongoDB Atlas

**Estado (2026-12-03):** **migración hecha y verificada en Atlas** (base `escuela`), incluidas
las referencias contra YugabyteDB. La aplicación usa Atlas solo con el perfil `cloud`; con el
perfil `local` (predeterminado) usa el MongoDB local, y lo que se escriba ahí no llega a Atlas.

| | Origen | Destino |
|---|---|---|
| Servidor | `mcp-mongodb`, MongoDB 8.2.12 (FCV 8.2) | Atlas M0 `AsistenteMCP`, MongoDB 8.0 |
| Base | `escuela` | `escuela` |

## Archivos

| Archivo | Función |
|---|---|
| `respaldar.sh` | `mongodump` de `escuela`, comprueba que el origen no cambió y genera las sumas SHA-256 |
| `esquema_mongodb.json` | Validadores e índices originales (JSON extendido, conserva tipos) |
| `restaurar.sh` | Colecciones con validador → documentos → índices → verificación |
| `comparar.sh` | Vuelca el destino y compara documentos, metadatos y referencias |
| `crear_colecciones.js`, `crear_indices.js`, `verificar.js` | Pasos que ejecuta `restaurar.sh` |
| `comparar_bson.py`, `comparar_metadatos.py` | Comparación byte por byte y de validadores e índices |
| `verificar_referencias.py` | Referencias contra YugabyteDB (sesión de solo lectura) |
| `comun.sh`, `conectar_destino.js`, `preparar_credenciales.py` | Utilidades y manejo de credenciales |
| `evidencias.js` | Consultas de solo lectura para las capturas |

## Credenciales

- Atlas: `BACKEND_JAVA/atlas-credentials.env` (`MONGODB_USERNAME`, `MONGODB_PASSWORD`,
  `MONGODB_URI`). Es el administrador; está excluido de git y debe tener permisos `600`.
- YugabyteDB: `YB_*` de `mcp-server/secretos.properties`.
- Los guiones nunca ponen la contraseña de Atlas en un comando: crean archivos temporales
  privados y los borran al terminar. Solo aceptan como destino el clúster `AsistenteMCP` o el
  contenedor temporal.
- Atlas debe permitir la IP actual (Network Access).

## 1. Respaldo

Con la aplicación apagada y `mcp-mongodb` encendido:

```bash
cd BACKEND_JAVA/scripts/atlas
./respaldar.sh
```

Queda en `~/Documentos/RespaldosAsistenteMCP/mongodb_<fecha>/` (fuera del repositorio y del
contenedor). Para comprobarlo: `cd <respaldo> && sha256sum -c SHA256SUMS`.

Respaldo vigente: `mongodb_20261203_003941`. **Si la aplicación escribe en MongoDB después de esa
fecha, hay que generar uno nuevo antes de migrar.**

## 2. Ensayo en un contenedor temporal

```bash
docker run -d --name atlas-ensayo-80 --tmpfs /data/db:size=2g --tmpfs /data/configdb \
  -e MONGO_INITDB_ROOT_USERNAME=raiz -e MONGO_INITDB_ROOT_PASSWORD=<clave temporal> mongo:8.0.38
CREDENCIALES=<archivo de ensayo> ./restaurar.sh <respaldo> ensayo   # URI mongodb://127.0.0.1:27017/
CREDENCIALES=<archivo de ensayo> ./comparar.sh  <respaldo> ensayo
docker rm -f -v atlas-ensayo-80
```

## 3. Migración definitiva (ya ejecutada; no repetir)

```bash
AUTORIZADO_ATLAS=SI ./restaurar.sh <respaldo> atlas
./comparar.sh <respaldo> atlas
```

- Exige que `escuela` no tenga colecciones en Atlas.
- No usa `--drop` ni desactiva la validación. Una inserción a la vez (`--stopOnError`).
- Si falla, **no repetir sin revisar** la bitácora (`bitacora_atlas_<fecha>/`, junto al
  respaldo). Corregida la causa:
  `AUTORIZADO_ATLAS=SI ./restaurar.sh <respaldo> atlas --reanudar`. Solo carga lo que falta y se
  niega si en el destino hay algo distinto del respaldo.

## 4. Capturas de evidencia

Desde esta carpeta (`mongosh` pide la contraseña; no queda en el comando):

```bash
docker run --rm -it -v "$PWD:/trabajo:ro" mongo:8.0.38 \
  mongosh "mongodb+srv://<host>/escuela" --username <usuario> --file /trabajo/evidencias.js
```

Del respaldo y la comparación: `cat <respaldo>/inventario.txt`, `sha256sum -c SHA256SUMS` y
`cat comparacion_atlas_<fecha>/resultado.txt`.

## Compatibilidad 8.2 → 8.0

- Sin características exclusivas de 8.2: validadores `$jsonSchema` básicos, índices versión 2
  (simples, compuestos, multillave, únicos) y tipos `objectId`, `int`, `double`, `string`, `bool`,
  `date`, `object`, `array`.
- `mongorestore` solo respalda oficialmente restaurar entre la misma versión mayor o FCV. Por eso
  no se usan los metadatos del volcado (`--noOptionsRestore --noIndexRestore`): la estructura se
  crea con los guiones y el resultado se compara byte por byte.
- La imagen `mongo:8.0` local (8.0.30) no arranca en un kernel 7.0; `mongo:8.0.38` sí.
- En `mongosh` 8.0.38, con una conexión abierta, `const {a, ...resto} = objeto` deja `resto`
  vacío, y `createIndex()` perdió los nombres de índice en el primer ensayo. Los guiones usan
  `createIndexes` con la definición completa y no usan esa construcción.

## Resultados del ensayo (2026-12-03, MongoDB 8.0.38)

- Documentos: 179,702 de 179,702 idénticos byte por byte (evaluaciones 161,383;
  historial_academico 8,319; trayectoria_academica 10,000).
- Índices: 19 de 19 idénticos (16 adicionales + 3 `_id_`). Validadores: 3 de 3 idénticos
  (`strict` / `error`), 0 documentos los incumplen. Verificación: 34 revisiones, 0 fallas.
- Referencias contra YugabyteDB: sin registros faltantes; 583,044 combinaciones
  grupo_materia/materia/grupo/profesor coinciden.
- Errores probados: destino con datos (se niega), duplicado y validación rechazada (se detiene),
  carga incompleta (`--reanudar` insertó solo los 13,319 pendientes), documento alterado (se niega
  a reanudar y la comparación lo señala).
- Duración local: carga 8 s, índices 4 s. En Atlas dependerá de la red y de los límites del plan.
- Tamaño en el ensayo: 203.62 MiB de datos + 13.65 MiB de índices = 217.27 MiB.

## Resultados de la migración definitiva (2026-12-03, Atlas MongoDB 8.0.39)

- Antes de importar: `escuela` no existía y el origen coincidía con el respaldo
  `mongodb_20261203_003941` (`dbHash`, conteos, índices y validadores).
- Documentos: 179,702 de 179,702 idénticos byte por byte. Validadores 3 de 3 e índices 19 de 19
  idénticos. Verificación: 34 revisiones, 0 fallas. Sin errores de inserción.
- Duración: carga 1372 s, índices 10 s.
- Espacio: 203.62 MiB de datos + 19.47 MiB de índices = 223.09 MiB (plan gratuito, 512 MB).
- Referencias contra YugabyteDB (2026-12-03 09:06): **correctas**, ningún registro faltante y
  583,044 combinaciones grupo_materia/materia/grupo/profesor coinciden. Evidencia en
  `comparacion_atlas_20261203_081940/referencias.txt`. El `resultado.txt` de esa carpeta dice
  `CON DIFERENCIAS` porque en esa primera ejecución YugabyteDB no permitía la IP.
- El origen seguía sin cambios después de importar.
- La IP pública debe estar en las listas de acceso de Atlas y de YugabyteDB Aeon.

## Usuario de la aplicación

El `mcp_user` local no se migra: en Atlas se creó otro para la aplicación (2026-12-03) con el rol
`read` sobre `escuela`. En *Specific Privileges* el campo de colección debe quedar **vacío**: si se
escribe un nombre, el permiso se limita a esa colección y las consultas fallan.

Comprobado desde Spring Boot el 2026-12-03 (solo lectura): sin acciones de escritura ni de
administración, 179,702 documentos y 19 índices, sin cambios después de las pruebas. La escritura
(solo en `evaluaciones`) se habilitó después, como se describe abajo, y se conserva para el despliegue.

## Pruebas de escritura (2026-12-03)

Para registrar evaluaciones, `mcp_user` tuvo `read` sobre `escuela` y un rol propio con la acción
`insert` solo sobre `escuela.evaluaciones`. Se crearon 2 documentos de prueba, que se borraron con el
administrador; las tres colecciones quedaron con el mismo SHA-256 que antes.
