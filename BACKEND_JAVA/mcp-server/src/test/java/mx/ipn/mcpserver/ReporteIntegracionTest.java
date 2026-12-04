package mx.ipn.mcpserver;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.mongodb.autoconfigure.MongoConnectionDetails;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba de integracion del expediente en PDF contra bases TEMPORALES. ESCRIBE en la base.
 *
 * Solo se ejecuta si REPORTES_IT=true, con YugabyteDB temporal en 127.0.0.1:15433 y MongoDB temporal en
 * otro puerto distinto de 27017. Necesita los datos de scripts/yugabyte e init.js/seed.js, la
 * tabla archivos y el estudiante T0001 sin historial ni inscripciones. Ver README.md.
 */
@EnabledIfEnvironmentVariable(named = "REPORTES_IT", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ReporteIntegracionTest {

    //YugabyteDB temporal (perfil cloud) o MySQL temporal (perfil local); nunca los puertos reales
    private static final String BASE_TEMPORAL = "//127\\.0\\.0\\.1:(15433|13307)/";

    @Value("${local.server.port}")
    private int puerto;
    @Value("${API_AUTH_TOKEN}")
    private String token;
    @Value("${spring.datasource.url}")
    private String urlBase;
    @Autowired
    private MongoConnectionDetails mongo;

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final HttpClient cliente = HttpClient.newHttpClient();

    @BeforeEach
    void soloBasesTemporales() {
        assertThat(urlBase).as("la prueba solo debe usar una base temporal").containsPattern(BASE_TEMPORAL);
        assertThat(mongo.getConnectionString().getHosts()).as("la prueba no debe usar un MongoDB real")
                .allMatch(servidor -> servidor.startsWith("127.0.0.1:") && !servidor.endsWith(":27017"));
    }

    @Test
    void descargaElExpedienteSinGuardarlo() throws Exception {
        int antes = listar("2025000003").size();

        HttpResponse<byte[]> respuesta = enviar("GET", "/estudiantes/2025000003/reporte");

        assertThat(respuesta.statusCode()).isEqualTo(200);
        assertThat(respuesta.headers().firstValue("Content-Type")).hasValue("application/pdf");
        //(9.6 + 9.3 + 9.5 + 9.8 + 9.4) / 5; el periodo en curso sale de las inscripciones activas
        assertThat(texto(respuesta.body())).contains("9.52", "2025-1", "2025-2", "2026-2",
                "SofíaRamírezTorres", "ProgramaciónI", "Primerparcial");
        assertThat(listar("2025000003")).hasSize(antes);
    }

    @Test
    void guardaElExpedienteEnElModuloDeArchivos() throws Exception {
        HttpResponse<byte[]> respuesta = enviar("POST", "/estudiantes/2025000003/reporte/guardar");

        assertThat(respuesta.statusCode()).isEqualTo(201);
        JsonNode creado = mapper.readTree(respuesta.body());
        int id = creado.path("id").asInt();
        assertThat(creado.path("nombre").asString()).isEqualTo("expediente_2025000003.pdf");
        assertThat(creado.path("tipoMime").asString()).isEqualTo("application/pdf");

        HttpResponse<byte[]> descarga = enviar("GET", "/estudiantes/2025000003/archivos/" + id + "/descargar");
        assertThat(descarga.statusCode()).isEqualTo(200);
        assertThat((long) descarga.body().length).isEqualTo(creado.path("tamano").asLong());
        assertThat(texto(descarga.body())).contains("SofíaRamírezTorres");

        assertThat(enviar("DELETE", "/estudiantes/2025000003/archivos/" + id).statusCode()).isEqualTo(200);
    }

    @Test
    void estudianteSinHistorialNiMateriasRecibeSuPdf() throws Exception {
        HttpResponse<byte[]> respuesta = enviar("GET", "/estudiantes/T0001/reporte");

        assertThat(respuesta.statusCode()).isEqualTo(200);
        assertThat(texto(respuesta.body()))
                .contains("Sinhistorialacadémicoregistrado.", "Sinmateriasencurso.", "Nodisponible");
    }

    @Test
    void estudianteInexistenteResponde404SinGuardar() throws Exception {
        assertThat(enviar("GET", "/estudiantes/NO_EXISTE/reporte").statusCode()).isEqualTo(404);
        assertThat(enviar("POST", "/estudiantes/NO_EXISTE/reporte/guardar").statusCode()).isEqualTo(404);
    }

    private String texto(byte[] pdf) throws IOException {
        StringBuilder texto = new StringBuilder();
        try (PdfReader lector = new PdfReader(pdf)) {
            PdfTextExtractor extractor = new PdfTextExtractor(lector);
            for (int pagina = 1; pagina <= lector.getNumberOfPages(); pagina++) {
                texto.append(extractor.getTextFromPage(pagina));
            }
        }
        return texto.toString().replaceAll("[\\s\\u00A0]+", "");
    }

    private JsonNode listar(String boleta) throws Exception {
        return mapper.readTree(enviar("GET", "/estudiantes/" + boleta + "/archivos").body());
    }

    private HttpResponse<byte[]> enviar(String metodo, String ruta) throws IOException, InterruptedException {
        HttpRequest solicitud = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta))
                .header("Authorization", "Bearer " + token)
                .method(metodo, HttpRequest.BodyPublishers.noBody())
                .build();
        return cliente.send(solicitud, HttpResponse.BodyHandlers.ofByteArray());
    }
}
