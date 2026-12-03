package mx.ipn.mcpserver;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * Prueba de integracion de los endpoints de archivos contra un MySQL TEMPORAL. ESCRIBE en la base.
 *
 * Solo se ejecuta si ARCHIVOS_IT=true y la base apunta a un MySQL temporal (nunca al puerto 3307,
 * que es el de la base real). Necesita en la base temporal el esquema de init.sql, la tabla archivos
 * (scripts/crear_tabla_archivos.sql), el programa TST y los estudiantes T0001, T0002 y T0003.
 * Ver README.md, seccion "Archivos de estudiantes".
 */
@EnabledIfEnvironmentVariable(named = "ARCHIVOS_IT", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ArchivoIntegracionTest {

    private static final long DIEZ_MB = 10L * 1024 * 1024;

    @Value("${local.server.port}")
    private int puerto;
    @Value("${API_AUTH_TOKEN}")
    private String token;
    @Value("${spring.datasource.url}")
    private String urlBase;

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final HttpClient cliente = HttpClient.newHttpClient();

    @BeforeEach
    void noEscribirEnLaBaseReal() {
        assumeFalse(urlBase.contains(":3307/"), "Esta prueba escribe datos: no se ejecuta contra la base real (puerto 3307)");
        assertThat(urlBase).as("la prueba solo debe usar el MySQL temporal").contains(":3317/");
    }

    @Test
    void flujoCompletoSubirListarDescargarYEliminar() throws Exception {
        assertThat(listar("T0001")).isEmpty();

        byte[] contenido = bytesAleatorios(2048);
        HttpResponse<byte[]> subida = subir("T0001", "foto.png", "image/png", contenido);
        assertThat(subida.statusCode()).isEqualTo(201);
        JsonNode creado = json(subida);
        int id = creado.path("id").asInt();
        assertThat(creado.path("nombre").asString()).isEqualTo("foto.png");
        assertThat(creado.path("tipoMime").asString()).isEqualTo("image/png");
        assertThat(creado.path("tamano").asLong()).isEqualTo(2048);
        assertThat(creado.path("fechaSubida").asString()).isNotBlank();
        assertThat(creado.has("contenido")).isFalse();

        //El listado solo trae metadatos
        HttpResponse<byte[]> listado = get("/estudiantes/T0001/archivos");
        assertThat(listado.statusCode()).isEqualTo(200);
        JsonNode lista = json(listado);
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).path("id").asInt()).isEqualTo(id);
        assertThat(lista.get(0).has("contenido")).isFalse();
        assertThat(new String(listado.body(), StandardCharsets.UTF_8)).doesNotContain("contenido");

        //Descarga: mismos bytes y cabeceras
        HttpResponse<byte[]> descarga = get("/estudiantes/T0001/archivos/" + id + "/descargar");
        assertThat(descarga.statusCode()).isEqualTo(200);
        assertThat(descarga.body()).isEqualTo(contenido);
        assertThat(descarga.headers().firstValue("Content-Type")).hasValue("image/png");
        assertThat(descarga.headers().firstValue("Content-Length")).hasValue("2048");
        assertThat(descarga.headers().firstValue("Content-Disposition").orElse("")).startsWith("attachment;").contains("foto.png");
        assertThat(descarga.headers().firstValue("X-Content-Type-Options")).hasValue("nosniff");

        //Otro estudiante no puede ver ni borrar ese archivo
        assertThat(get("/estudiantes/T0002/archivos/" + id + "/descargar").statusCode()).isEqualTo(404);
        assertThat(delete("/estudiantes/T0002/archivos/" + id).statusCode()).isEqualTo(404);
        assertThat(listar("T0002")).isEmpty();
        assertThat(get("/estudiantes/T0001/archivos/" + id + "/descargar").statusCode()).isEqualTo(200);

        HttpResponse<byte[]> baja = delete("/estudiantes/T0001/archivos/" + id);
        assertThat(baja.statusCode()).isEqualTo(200);
        assertThat(json(baja).path("id").asInt()).isEqualTo(id);
        assertThat(listar("T0001")).isEmpty();
        assertThat(get("/estudiantes/T0001/archivos/" + id + "/descargar").statusCode()).isEqualTo(404);
        assertThat(delete("/estudiantes/T0001/archivos/" + id).statusCode()).isEqualTo(404);
    }

    @Test
    void unEstudiantePuedeTenerVariosArchivosDelMasRecienteAlMasAntiguo() throws Exception {
        int pdf = json(subir("T0003", "uno.pdf", "application/pdf", "%PDF-1.4 uno".getBytes())).path("id").asInt();
        int jpg = json(subir("T0003", "dos.jpg", "image/jpeg", bytesAleatorios(10))).path("id").asInt();

        JsonNode lista = listar("T0003");
        assertThat(lista).hasSize(2);
        assertThat(lista.get(0).path("id").asInt()).isEqualTo(jpg);
        assertThat(lista.get(1).path("id").asInt()).isEqualTo(pdf);

        assertThat(delete("/estudiantes/T0003/archivos/" + pdf).statusCode()).isEqualTo(200);
        assertThat(delete("/estudiantes/T0003/archivos/" + jpg).statusCode()).isEqualTo(200);
        assertThat(listar("T0003")).isEmpty();
    }

    @Test
    void rechazaArchivosVaciosTiposNoPermitidosYEstudiantesInexistentes() throws Exception {
        assertThat(subir("T0001", "vacio.pdf", "application/pdf", new byte[0]).statusCode()).isEqualTo(400);
        HttpResponse<byte[]> texto = subir("T0001", "notas.txt", "text/plain", "hola".getBytes());
        assertThat(texto.statusCode()).isEqualTo(400);
        assertThat(json(texto).path("codigo").asString()).isEqualTo("TIPO_NO_PERMITIDO");
        assertThat(subir("T0001", "imagen.gif", "image/gif", bytesAleatorios(10)).statusCode()).isEqualTo(400);
        assertThat(subir("NOEXISTE", "a.pdf", "application/pdf", bytesAleatorios(10)).statusCode()).isEqualTo(404);
        assertThat(get("/estudiantes/NOEXISTE/archivos").statusCode()).isEqualTo(404);
        assertThat(get("/estudiantes/NOEXISTE/archivos/1/descargar").statusCode()).isEqualTo(404);
        assertThat(delete("/estudiantes/NOEXISTE/archivos/1").statusCode()).isEqualTo(404);

        //Peticion multipart sin la parte "archivo"
        assertThat(subirParte("T0001", "otro", "a.pdf", "application/pdf", bytesAleatorios(10)).statusCode()).isEqualTo(400);

        assertThat(listar("T0001")).isEmpty();
    }

    @Test
    void elLimiteDeDiezMegabytesSeAplica() throws Exception {
        HttpResponse<byte[]> exacto = subir("T0002", "justo.pdf", "application/pdf", new byte[(int) DIEZ_MB]);
        assertThat(exacto.statusCode()).isEqualTo(201);
        assertThat(json(exacto).path("tamano").asLong()).isEqualTo(DIEZ_MB);

        HttpResponse<byte[]> excedido = subir("T0002", "grande.pdf", "application/pdf", new byte[(int) DIEZ_MB + 1]);
        assertThat(excedido.statusCode()).isEqualTo(413);
        assertThat(json(excedido).path("codigo").asString()).isEqualTo("ARCHIVO_DEMASIADO_GRANDE");

        //El de 10 MB se guardo completo y el excedido no
        JsonNode lista = listar("T0002");
        assertThat(lista).hasSize(1);
        int id = lista.get(0).path("id").asInt();
        assertThat(get("/estudiantes/T0002/archivos/" + id + "/descargar").body()).hasSize((int) DIEZ_MB);
        assertThat(delete("/estudiantes/T0002/archivos/" + id).statusCode()).isEqualTo(200);
    }

    @Test
    void conservaLosAcentosEnElNombreYLoCodificaEnLaDescarga() throws Exception {
        int id = json(subir("T0001", "Constancia Matrícula ñandú.pdf", "application/pdf", "%PDF-1.4".getBytes())).path("id").asInt();

        assertThat(listar("T0001").get(0).path("nombre").asString()).isEqualTo("Constancia Matrícula ñandú.pdf");
        HttpResponse<byte[]> descarga = get("/estudiantes/T0001/archivos/" + id + "/descargar");
        assertThat(descarga.headers().firstValue("Content-Disposition").orElse(""))
                .contains("filename*=UTF-8''Constancia%20Matr%C3%ADcula%20%C3%B1and%C3%BA.pdf");

        assertThat(delete("/estudiantes/T0001/archivos/" + id).statusCode()).isEqualTo(200);
    }

    @Test
    void unEstudianteConArchivosNoSePuedeEliminarYSinArchivosSi() throws Exception {
        String boleta = "TMP" + UUID.randomUUID().toString().substring(0, 8);
        String telefono = String.valueOf(5_600_000_000L + (System.nanoTime() % 99_999_999L));
        HttpResponse<byte[]> alta = enviar(HttpRequest.newBuilder(uri("/estudiantes/registrarEstudiante"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"nombre\":\"Temporal Archivos\",\"boleta\":\"" + boleta
                        + "\",\"correo\":\"tmp@tmp.mx\",\"telefono\":\"" + telefono + "\",\"programaAcademico\":\"TST\"}"))
                .build());
        assertThat(alta.statusCode()).isEqualTo(201);

        //Sin archivos: el estudiante se podria eliminar; con un archivo, la FK RESTRICT lo impide (409)
        int id = json(subir(boleta, "a.png", "image/png", bytesAleatorios(10))).path("id").asInt();
        HttpResponse<byte[]> bloqueado = delete("/estudiantes/eliminarEstudiante/" + boleta);
        assertThat(bloqueado.statusCode()).isEqualTo(409);
        assertThat(json(bloqueado).path("codigo").asString()).isEqualTo("ESTUDIANTE_CON_DEPENDENCIAS");
        assertThat(get("/estudiantes/" + boleta).statusCode()).isEqualTo(200);
        assertThat(listar(boleta)).hasSize(1);

        assertThat(delete("/estudiantes/" + boleta + "/archivos/" + id).statusCode()).isEqualTo(200);
        assertThat(delete("/estudiantes/eliminarEstudiante/" + boleta).statusCode()).isEqualTo(200);
        assertThat(get("/estudiantes/" + boleta).statusCode()).isEqualTo(404);
    }

    @Test
    void laDocumentacionOpenApiPermiteElegirElArchivoYLosEndpointsExistentesSiguenIgual() throws Exception {
        JsonNode subida = json(get("/v3/api-docs")).path("paths").path("/estudiantes/{boleta}/archivos").path("post");
        JsonNode multipart = subida.path("requestBody").path("content").path("multipart/form-data").path("schema");
        assertThat(multipart.toString()).contains("archivo").contains("binary");

        assertThat(get("/estudiantes/T0001").statusCode()).isEqualTo(200);
        assertThat(json(get("/estudiantes/T0001")).path("boleta").asString()).isEqualTo("T0001");
    }

    //-------- utilidades --------

    private JsonNode listar(String boleta) throws Exception {
        HttpResponse<byte[]> respuesta = get("/estudiantes/" + boleta + "/archivos");
        assertThat(respuesta.statusCode()).isEqualTo(200);
        return json(respuesta);
    }

    private HttpResponse<byte[]> subir(String boleta, String nombre, String tipo, byte[] contenido) throws Exception {
        return subirParte(boleta, "archivo", nombre, tipo, contenido);
    }

    private HttpResponse<byte[]> subirParte(String boleta, String campo, String nombre, String tipo, byte[] contenido) throws Exception {
        String limite = "----prueba" + UUID.randomUUID();
        ByteArrayOutputStream cuerpo = new ByteArrayOutputStream(contenido.length + 512);
        cuerpo.write(("--" + limite + "\r\nContent-Disposition: form-data; name=\"" + campo + "\"; filename=\"" + nombre
                + "\"\r\nContent-Type: " + tipo + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        cuerpo.write(contenido);
        cuerpo.write(("\r\n--" + limite + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return enviar(HttpRequest.newBuilder(uri("/estudiantes/" + boleta + "/archivos"))
                .header("Content-Type", "multipart/form-data; boundary=" + limite)
                .POST(HttpRequest.BodyPublishers.ofByteArray(cuerpo.toByteArray())).build());
    }

    private HttpResponse<byte[]> get(String ruta) throws Exception {
        return enviar(HttpRequest.newBuilder(uri(ruta)).GET().build());
    }

    private HttpResponse<byte[]> delete(String ruta) throws Exception {
        return enviar(HttpRequest.newBuilder(uri(ruta)).DELETE().build());
    }

    private HttpResponse<byte[]> enviar(HttpRequest solicitud) throws Exception {
        HttpRequest autorizada = HttpRequest.newBuilder(solicitud, (nombre, valor) -> true)
                .header("Authorization", "Bearer " + token)
                .build();
        return cliente.send(autorizada, HttpResponse.BodyHandlers.ofByteArray());
    }

    private JsonNode json(HttpResponse<byte[]> respuesta) throws Exception {
        return mapper.readTree(new String(respuesta.body(), StandardCharsets.UTF_8));
    }

    private URI uri(String ruta) {
        return URI.create("http://localhost:" + puerto + ruta.replace(" ", "%20"));
    }

    private byte[] bytesAleatorios(int n) {
        byte[] datos = new byte[n];
        new java.util.Random(n).nextBytes(datos);
        //Que no sea todo ceros para detectar truncamientos
        if (n > 0) Arrays.fill(datos, 0, Math.min(n, 4), (byte) 0x7F);
        return datos;
    }
}
