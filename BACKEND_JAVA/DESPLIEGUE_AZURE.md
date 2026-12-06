# Despliegue del mcp-server en Azure App Service (F1)

Se publica **solo el `mcp-server`**: Linux, Java 21, Java SE, un JAR, perfil `cloud`
(YugabyteDB y MongoDB Atlas), Gmail SMTP, tokens Bearer, HTTPS obligatorio y Swagger UI. No se
publican el frontend, el `agent` ni Ollama. **Estado: desplegado el 2026-12-05 en Chile Central.**

En los comandos, `<GRUPO>` es el grupo de recursos y `<APP>` el nombre de la aplicación.

## Despliegue realizado (2026-12-05)

| Dato | Valor |
|---|---|
| URL | <https://asistentemcp-dbbqepcsazc2akck.chilecentral-01.azurewebsites.net> |
| Swagger UI | <https://asistentemcp-dbbqepcsazc2akck.chilecentral-01.azurewebsites.net/swagger-ui/index.html> |
| Región | **Chile Central** |
| Aplicación / grupo / plan | `asistentemcp` / `rg-asistente-mcp` / `plan-asistente-mcp` (F1) |
| Entorno | Linux, Java 21, Java SE; HTTPS obligatorio |

Hecho: pasos 1 a 7. IP de salida agregadas en YugabyteDB y Atlas (31). Arranque con perfil `cloud`
en el puerto 80 en unos 20 s. Pruebas públicas de solo lectura: **16/16** (incluidas las 13 tools y
un PDF de 116 KB). Permisos de escritura de YugabyteDB activos desde el 2026-12-04.
Paso 9 (escritura, archivos y un correo desde Azure): **16/16** el 2026-12-05 con
`python3 scripts/azure/probar_escritura.py <URL> <correo>`; Gmail aceptó el mensaje desde el plan F1.
Lo creado se eliminó y el total de estudiantes quedó igual.
**Pendiente:** confirmar que el correo llegó y reunir las capturas (paso 10).

Incidencias:

- **East US** fue rechazada por la directiva de regiones de la suscripción. Las permitidas se ven en
  el portal, en **Directiva → Tareas**.
- **North Central US** tenía cuota 0 de instancias F1; **Chile Central** sí permitió crearla.
- La carga de `root.crt` sin un JAR previo deja el comando en `Starting the site`, aunque el archivo
  sí se copia (se ve en el registro). El JAR se subió con `--async true`.

## Reparto

| Paso | En el portal (tú) | Desde la terminal |
|---|---|---|
| 1. Compilar y preparar archivos | | Sí |
| 2. Crear la aplicación F1 | Sí | |
| 3. Iniciar sesión en Azure CLI | Escribir el código en el navegador | Lanza el comando |
| 4. HTTPS obligatorio y registros | (alternativa) | Sí |
| 5. IP de salida en Atlas y YugabyteDB | Sí (agregarlas) | Obtenerlas |
| 6. Variables, certificado y JAR | (alternativa para variables) | Sí |
| 7. Pruebas públicas de lectura | | Sí |
| 8. Permisos de escritura | Atlas: ya asignado | YugabyteDB |
| 9. Pruebas de escritura y correo | Indicar destinatario y capturar | Sí |
| 10. Evidencias | Capturas | Registros y resultados |

## Antes de empezar

- Una suscripción de Azure activa (por ejemplo, Azure for Students) **sin crear nada de pago**.
- Los clústeres de YugabyteDB y Atlas activos (el gratuito de YugabyteDB se pausa tras 10 días sin
  uso y se elimina a los 15).
- La rama a publicar integrada en `main`.

## 1. Compilar y preparar los archivos

Desde `BACKEND_JAVA`:

```bash
(cd mcp-server && ./mvnw -o clean package -DskipTests)
python3 scripts/azure/preparar_configuracion.py
P=~/Documentos/RespaldosAsistenteMCP/azure/paquete; mkdir -p $P && chmod 700 $P
cp mcp-server/target/mcp-server-0.0.1-SNAPSHOT.jar $P/app.jar
cp ~/.postgresql/root.crt $P/root.crt
cp ~/Documentos/RespaldosAsistenteMCP/azure/appsettings.json $P/
```

`preparar_configuracion.py` genera **tokens nuevos** para la aplicación publicada y el archivo de
variables, ambos fuera del repositorio y con permisos `600`. No imprime valores.

| Variable | Valor |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `cloud` |
| `JAVA_OPTS` | `-Dserver.port=80 -Xms128m -Xmx384m -XX:MaxMetaspaceSize=192m -XX:+UseSerialGC` |
| `WEBSITES_CONTAINER_START_TIME_LIMIT` | `600` (segundos; el CPU de F1 es compartido) |
| `SERVER_FORWARD_HEADERS_STRATEGY` | `framework` (para que Swagger use `https`) |
| `JPA_SHOW_SQL` | `false` |
| `YB_SSLROOTCERT` | `/home/site/certs/root.crt` |
| `YB_HOST`, `YB_USER`, `YB_PASSWORD` | De `secretos.properties` (`mcp_user`) |
| `ATLAS_HOST`, `ATLAS_USER`, `ATLAS_PASSWORD` | De `secretos.properties` (`mcp_user`) |
| `GMAIL_USER`, `GMAIL_APP_PASSWORD` | De `secretos.properties` |
| `API_AUTH_TOKEN`, `MCP_AUTH_TOKEN` | Nuevos, distintos entre sí y de los locales |

**Puerto:** la aplicación usa 5000 en local; en Azure `-Dserver.port=80` lo cambia sin tocar código.
**Memoria:** F1 ofrece 1 GB. En un ensayo local con ese límite, puerto 80 y estas variables, el
`mcp-server` arrancó en unos 32 s y usó cerca de 365 MB, incluso generando el PDF. En Azure el
arranque será más lento.

## 2. Crear la aplicación (portal)

<https://portal.azure.com> → **Create a resource** → **Web App**.

| Campo | Valor |
|---|---|
| Resource Group | Nuevo: `rg-asistente-mcp` |
| Name | Uno libre, por ejemplo `asistente-mcp-escom` |
| Publish | **Code** |
| Runtime stack | **Java 21** |
| Java web server stack | **Java SE (Embedded Web Server)** |
| Operating System | **Linux** |
| Region | Una permitida por la suscripción, cercana a las bases |
| Pricing plan | Nuevo, **Free F1** |

En las demás pestañas no agregues base de datos, Application Insights, redes ni GitHub Actions.
En **Review + create** confirma que el plan diga **F1 / Free** antes de crear. Si F1 no aparece,
cambia de región; no elijas un plan de pago.

Anota el nombre y el **Default domain** que muestra **Overview** (puede incluir un sufijo
aleatorio).

## 3. Azure CLI

No está instalado en el equipo. Se usa en un contenedor, sin instalar nada en el sistema:

```bash
az() { docker run --rm -v $HOME/.azure-asistente:/root/.azure \
  -v $HOME/Documentos/RespaldosAsistenteMCP/azure/paquete:/paquete:ro \
  mcr.microsoft.com/azure-cli az "$@"; }
az login --use-device-code     # abre la página indicada y escribe el código
az account show --query "{suscripcion:name, estado:state}" -o table
az webapp config show -g <GRUPO> -n <APP> --query linuxFxVersion   # debe indicar JAVA|21
```

La sesión queda en `~/.azure-asistente`. Al terminar: `az logout`.

## 4. HTTPS obligatorio y registros

```bash
az webapp update -g <GRUPO> -n <APP> --https-only true --output none
az webapp log config -g <GRUPO> -n <APP> --docker-container-logging filesystem --output none
```

En el portal: **Settings → Configuration → General settings → HTTPS Only: On**.

## 5. IP de salida de Azure en las bases

```bash
az webapp show -g <GRUPO> -n <APP> --query possibleOutboundIpAddresses -o tsv | tr ',' '\n'
```

En el portal: **Properties → Additional Outbound IP Addresses**. Hay que permitir **todas**.

- **YugabyteDB Aeon:** clúster → **Settings → Network Access → IP Allow Lists → Add List**. Nombre
  `azure-app-service`; pega las IP separadas por comas (máximo 100 reglas por clúster).
- **Atlas:** **Security → Database & Network Access → IP Access List → Add IP Address**, una por
  una, con el comentario `azure`.

No uses `0.0.0.0/0`. Espera a que ambas consolas muestren los cambios como activos. Las IP cambian
si se borra la aplicación o se cambia de plan.

## 6. Variables, certificado y JAR

```bash
az webapp config appsettings set -g <GRUPO> -n <APP> --settings @/paquete/appsettings.json --output none
az webapp deploy -g <GRUPO> -n <APP> --src-path /paquete/root.crt --type static --target-path /home/site/certs/root.crt
az webapp deploy -g <GRUPO> -n <APP> --src-path /paquete/app.jar --type jar
az webapp log tail -g <GRUPO> -n <APP>        # Ctrl+C para salir
```

Usa siempre `--output none` con las variables: sin eso el comando imprime los valores.
Alternativa en el portal para las variables: **Settings → Environment variables → Advanced edit** y
pegar el contenido de `appsettings.json` (abrirlo sin compartir pantalla). `root.crt` es un
certificado público de la autoridad del clúster, no una clave.

En el registro deben aparecer `Tomcat started on port 80` y `Started McpServerApplication`.

| Si falla | Revisar |
|---|---|
| Tiempo de espera hacia la base | IP de salida en ambas consolas; clúster pausado |
| `root.crt` no existe | Repetir el comando del certificado; comprobar la ruta en **SSH** |
| Error de autenticación | Variables `YB_*` o `ATLAS_*` |
| El contenedor no responde a tiempo | `JAVA_OPTS` y `WEBSITES_CONTAINER_START_TIME_LIMIT` |
| `deploy` agota el tiempo | Revisar el registro antes de repetir: la aplicación puede estar arrancando |

## 7. Pruebas desde la URL pública (solo lectura)

```bash
python3 scripts/azure/probar_publico.py https://<DOMINIO>
```

Comprueba Swagger, la redirección a HTTPS, el rechazo sin token (401), con token incorrecto (401) y
con tokens cruzados (403), los cinco listados, las 13 tools y un PDF. Guarda las evidencias sin
tokens en `~/Documentos/RespaldosAsistenteMCP/azure/`.

En el navegador: `https://<DOMINIO>/swagger-ui/index.html` → **Authorize** → valor de
`API_AUTH_TOKEN` de `credenciales_azure.properties`.

## 8. Permisos mínimos de las bases

| Base | `mcp_user` para la aplicación publicada |
|---|---|
| Atlas | `read` en `escuela` y el rol `insertar_evaluaciones` (`insert` en `evaluaciones`). **Ya asignado y se conserva** |
| YugabyteDB | `SELECT` en las 10 tablas; `INSERT`, `UPDATE`, `DELETE` en `estudiantes`, `profesores`, `materias`, `grupos`, `programas_academicos`; `INSERT`, `DELETE` en `archivos` |

Para conceder la escritura en YugabyteDB (requiere las líneas
`# YB_ADMIN_USER=` y `# YB_ADMIN_PASSWORD=` en `secretos.properties`):

```bash
python3 scripts/yugabyte/administrar.py scripts/yugabyte/permisos_escritura_mcp_user.sql
python3 scripts/yugabyte/administrar.py scripts/yugabyte/ver_permisos_mcp_user.sql
```

Para volver a solo lectura después de la evaluación:

```bash
python3 scripts/yugabyte/administrar.py scripts/yugabyte/retirar_permisos_escritura_mcp_user.sql
```

## 9. Pruebas de escritura y correo en la URL pública

Con registros identificables (`PRUEBA ...`), desde Swagger UI:

1. Registrar un estudiante de prueba con un correo `@alumno.mx` (no se envía bienvenida).
2. Cambiar su correo por la dirección de destino y ejecutar **una vez**
   `POST /estudiantes/{boleta}/enviarExpediente`.
3. Subir, descargar y eliminar un archivo; generar y guardar el expediente.
4. Eliminar los archivos y el estudiante.

**Hacer el paso 2 en cuanto se despliegue.** Microsoft indica que el SMTP autenticado por el puerto
587 no está restringido en Azure, pero no encontramos una confirmación específica para el plan F1,
y el envío desde Azure no se ha probado.

## 10. Evidencias para el informe

- Portal: **Overview** (URL, plan F1, Linux), **Configuration** (Java 21, HTTPS Only) y lista de
  **nombres** de variables con los valores ocultos.
- Listas de IP en Atlas y YugabyteDB.
- Registro de arranque (perfil `cloud`, puerto 80).
- `resumen.txt` de `probar_publico.py`.
- Swagger UI público con **Authorize** y respuestas 401 y 200.
- Correo recibido con el PDF, y subida y descarga de un archivo.
- Diagrama: cliente → HTTPS → App Service (`mcp-server`) → YugabyteDB (TLS), Atlas (TLS) y Gmail
  SMTP.

Antes de capturar, comprueba que no se vean tokens, contraseñas ni la cabecera `Authorization`.

## Límites de F1 y entrega

- 60 minutos de CPU al día, sin **Always On** (la primera petición tras un rato inactiva tarda) y
  ancho de banda reducido. Evita reinicios repetidos y abre la URL antes de la demostración.
- Pocas conexiones en YugabyteDB: no ejecutes a la vez la aplicación local con el perfil `cloud`.
- La credencial de prueba para el docente sería `API_AUTH_TOKEN` de Azure (nunca en GitHub; solo en
  el documento privado de Moodle). Con permisos de escritura, ese token permite modificar o borrar
  registros y enviar correos desde la cuenta de Gmail: retira los permisos y cambia el token al
  terminar la evaluación.

## Referencias

- [Java en App Service](https://learn.microsoft.com/en-us/azure/app-service/configure-language-java-deploy-run)
- [Variables de App Service](https://learn.microsoft.com/en-us/azure/app-service/reference-app-settings)
- [Despliegue de archivos](https://learn.microsoft.com/en-us/azure/app-service/deploy-zip)
- [Límites del plan](https://learn.microsoft.com/en-us/azure/azure-resource-manager/management/azure-subscription-service-limits)
- [IP de salida](https://learn.microsoft.com/en-us/azure/app-service/overview-inbound-outbound-ips)
- [SMTP saliente](https://learn.microsoft.com/en-us/troubleshoot/azure/virtual-network/troubleshoot-outbound-smtp-connectivity)
- [Listas de IP en YugabyteDB Aeon](https://docs.yugabyte.com/stable/yugabyte-cloud/cloud-secure-clusters/add-connections/)
