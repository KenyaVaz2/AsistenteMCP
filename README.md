# Asistente MCP: Agente académico

Proyecto escolar. Es un agente que consulta y modifica información académica
(estudiantes, profesores, materias, grupos, horarios y evaluaciones) mediante
tools MCP, con backend en Java y Spring Boot. Todo el sistema está publicado en la nube.

## Arquitectura

Diagrama completo: [BACKEND_JAVA/docs/arquitectura.pdf](BACKEND_JAVA/docs/arquitectura.pdf).

```text
Navegador ──HTTPS──> Front React (Netlify)
                         │
                         ├─ POST /chat ──────> agent (Azure) ──HTTPS──> Ollama qwen3:8b (Google Colab + cloudflared)
                         │                        │
                         │                        └─ MCP /mcp ──┐
                         └─ REST (catálogo, horarios, reportes) ─┴─> mcp-server (Azure) ──> YugabyteDB Aeon
                                                                                        ├─> MongoDB Atlas
                                                                                        └─> Gmail SMTP
```

| Parte | Dónde | Función |
|---|---|---|
| Frontend (React) | Netlify | Chat, catálogo, horarios y reportes (expediente en PDF y envío por correo) |
| `agent` | Azure App Service F1 | Recibe el chat (`POST /chat`), pide la decisión al modelo y ejecuta la tool en el `mcp-server` |
| `mcp-server` | Azure App Service F1 | Expone las 13 tools MCP (`/mcp`) y los endpoints REST (archivos, expediente PDF y correo); accede a las bases de datos |
| Ollama (`qwen3:8b`) | Google Colab con GPU | Modelo de lenguaje; un túnel de cloudflared lo hace accesible al `agent` |
| YugabyteDB Aeon | Nube | Datos relacionales (10 tablas) |
| MongoDB Atlas | Nube | Historial académico y evaluaciones (3 colecciones) |
| Gmail SMTP | Google | Envío del expediente por correo (solo lo usa el `mcp-server`) |

**Tecnologías:** Java 21, Spring Boot 4.2.0, Spring AI 2.1.0 (servidor MCP), Spring Data JPA y
MongoDB, Spring Security (tokens Bearer), springdoc 3.1.1 (Swagger UI), OpenPDF 2.0.3, Spring Mail,
React 19, Vite 7, YugabyteDB Aeon, MongoDB Atlas, Ollama, Azure App Service, Netlify y Google Colab.

Detalle en [BACKEND_JAVA/README.md](BACKEND_JAVA/README.md): las
[13 tools MCP](BACKEND_JAVA/README.md#las-13-tools-mcp),
[API REST y Swagger](BACKEND_JAVA/README.md#api-rest-y-swagger),
[autenticación](BACKEND_JAVA/README.md#autenticación),
[resultados de pruebas](BACKEND_JAVA/README.md#pruebas-y-resultados) y
[limitaciones](BACKEND_JAVA/README.md#limitaciones-conocidas).

## Aplicación publicada

| Parte | URL |
|---|---|
| Frontend | <https://stupendous-semolina-24c2ad.netlify.app> |
| `agent` | <https://asistentemcp-agent-cgabbnc3bxadcbb9.chilecentral-01.azurewebsites.net> |
| `mcp-server` (Swagger UI) | <https://asistentemcp-dbbqepcsazc2akck.chilecentral-01.azurewebsites.net/swagger-ui/index.html> |
| Modelo de lenguaje | [Notebook en Colab](https://colab.research.google.com/drive/1N-wl-E0TIB_3xJD7Eaw4gpR2LCrC8CpI?usp=sharing) (copia en [`BACKEND_JAVA/colab/ollama_colab.ipynb`](BACKEND_JAVA/colab/ollama_colab.ipynb)) |

## Cómo ejecutarlo y probarlo

No hay que instalar nada: todo corre en la nube. Solo se necesita un navegador y una cuenta de Google
(para Colab).

### 1. Obtener el token

El token no está en el repositorio. Está en la carpeta de Drive de la entrega, en el documento
**`3_Accesos_y_guia_de_pruebas.pdf`**:
<https://drive.google.com/drive/folders/1FGjkglxnRNvHSathAa9wqc_u0o9KkrFS>

Se usa el valor de `API_AUTH_TOKEN` (la API no tiene usuario ni contraseña, solo token Bearer).
Todas las peticiones llevan `Authorization: Bearer <API_AUTH_TOKEN>`; sin token responden 401.

### 2. Encender el modelo en Colab (para el chat)

1. Abrir el [notebook](https://colab.research.google.com/drive/1N-wl-E0TIB_3xJD7Eaw4gpR2LCrC8CpI?usp=sharing).
2. Elegir **GPU T4**: Entorno de ejecución → Cambiar tipo de entorno de ejecución.
3. Ejecutar todo (Entorno de ejecución → Ejecutar todo) y pegar el `API_AUTH_TOKEN` cuando lo pida
   la sección 5 (no se muestra al escribirlo).

El notebook instala Ollama, descarga `qwen3:8b`, abre el túnel de cloudflared y le avisa al `agent` su
URL (`POST /admin/ollama`). La primera vez tarda unos minutos. Para comprobar que quedó registrado:

```bash
curl -H "Authorization: Bearer <API_AUTH_TOKEN>" \
  https://asistentemcp-agent-cgabbnc3bxadcbb9.chilecentral-01.azurewebsites.net/admin/ollama
```

Notas:

- La pestaña de Colab debe seguir abierta mientras se prueba el chat.
- Si el `agent` se reinicia o Colab se desconecta, hay que ejecutar de nuevo el notebook.
- Una sola persona a la vez debe ejecutar el notebook: el `agent` usa la última URL que recibe.

### 3. Abrir el frontend

1. Entrar a <https://stupendous-semolina-24c2ad.netlify.app> y escribir el token en **Token de acceso**.
2. **Chat:** escribir una consulta, por ejemplo «¿Qué materias hay en el catálogo?». Con el modelo real
   puede tardar hasta unos 100 s.
3. **Catálogo, Horarios y Reportes** (expediente en PDF y envío por correo): funcionan solo con el
   token; no dependen del modelo.

### 4. Probar la API en Swagger UI (opcional)

Abrir [Swagger UI](https://asistentemcp-dbbqepcsazc2akck.chilecentral-01.azurewebsites.net/swagger-ui/index.html),
pulsar **Authorize** y pegar el `API_AUTH_TOKEN` (solo el valor, sin la palabra Bearer).

El `agent` y el `mcp-server` corren en el plan gratuito F1 (sin *Always On*): la primera petición tras
un rato sin uso tarda más.

## Estructura

| Carpeta | Contenido |
|---|---|
| `BACKEND_JAVA/agent` | Servicio del chat |
| `BACKEND_JAVA/mcp-server` | Servidor MCP y API REST |
| `BACKEND_JAVA/frontend` | Frontend React: chat, catálogo, horarios y reportes |
| `BACKEND_JAVA/colab` | Notebook de Colab que enciende Ollama y lo conecta con el `agent` |
| `BACKEND_JAVA/docs` | Diagrama de arquitectura, guía técnica en PDF y diccionario de datos |
| `proyectoBackend/poc-mpc/db` | Scripts de creación y datos de las bases (referencia) |

**Modelo de datos:** [Diccionario de datos](BACKEND_JAVA/docs/Diccionario_de_datos.md) (10 tablas de
YugabyteDB, 3 colecciones de MongoDB Atlas y el diagrama entidad-relación; también en
[PDF](BACKEND_JAVA/docs/Diccionario_de_datos.pdf)). El script SQL de la entrega (DDL y DML) está en
la carpeta de Drive.

**Guía técnica en PDF:** [BACKEND_JAVA/docs/Guia_AsistenteMCP.pdf](BACKEND_JAVA/docs/Guia_AsistenteMCP.pdf).

---

## Estado del proyecto

Actualizado el 14 de diciembre de 2026. Frontend en Netlify, `agent` y `mcp-server` en Azure y modelo
en Google Colab, todo publicado y probado desde el navegador.

### Lo que ya está

- [x] Backend en Spring Boot separado por capas (controller, service, dao, dto, entity)
- [x] Más de 5 entidades en la base relacional
- [x] 13 tools MCP
- [x] Chat con el contrato `POST /chat`
- [x] Endpoints REST en `mcp-server`, documentados con Swagger UI
- [x] CRUD REST de cinco entidades: estudiante, profesor, materia, grupo y programa académico
- [x] Validación de datos y manejo de excepciones
- [x] Archivos de estudiantes: subir, listar, descargar y eliminar (PDF, JPG y PNG)
- [x] Expediente académico en PDF: descarga y envío por correo (Gmail SMTP)
- [x] Acceso a la API REST y a `/mcp` protegido con tokens Bearer
- [x] Datos en YugabyteDB (201,409 registros) y MongoDB Atlas (179,702 documentos)
- [x] `mcp-server` y `agent` en Azure App Service F1 (Chile Central), con CORS configurable
- [x] Frontend en Netlify: chat, catálogo, horarios y reportes
- [x] Notebook de Colab que enciende Ollama (`qwen3:8b`) y registra su túnel en el `agent`
- [x] [Diccionario de datos](BACKEND_JAVA/docs/Diccionario_de_datos.md) y diagrama entidad-relación
- [x] Guía técnica en PDF y código en GitHub

### Pendiente

- [ ] Confirmar con el docente que React (en lugar de Angular) cumple el requisito del frontend
- [ ] Probar las 13 consultas con el modelo real
- [ ] Al terminar la evaluación: retirar los permisos de escritura de la base y cambiar los tokens
