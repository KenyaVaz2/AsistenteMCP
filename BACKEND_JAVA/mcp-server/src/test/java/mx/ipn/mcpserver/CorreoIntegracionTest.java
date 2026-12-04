package mx.ipn.mcpserver;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.mongodb.autoconfigure.MongoConnectionDetails;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Prueba de integracion del correo contra bases TEMPORALES, con el envio SIMULADO. ESCRIBE en la base.
 * Solo se ejecuta si CORREO_IT=true y YugabyteDB temporal en 127.0.0.1:15433. Necesita el programa TST y
 * el estudiante T0001 (con correo de un dominio no bloqueado).
 */
@EnabledIfEnvironmentVariable(named = "CORREO_IT", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CorreoIntegracionTest {

    //YugabyteDB temporal (perfil cloud) o MySQL temporal (perfil local); nunca los puertos reales
    private static final String BASE_TEMPORAL = "//127\\.0\\.0\\.1:(15433|13307)/";

    @Value("${local.server.port}")
    private int puerto;
    @Value("${API_AUTH_TOKEN}")
    private String tokenApi;
    @Value("${MCP_AUTH_TOKEN}")
    private String tokenMcp;
    @Value("${spring.datasource.url}")
    private String urlBase;

    @Autowired
    private MongoConnectionDetails mongo;

    @MockitoBean
    private JavaMailSender mailSender;

    private final HttpClient cliente = HttpClient.newHttpClient();
    private final JsonMapper mapper = JsonMapper.builder().build();

    @BeforeEach
    void preparar() {
        assertThat(urlBase).as("la prueba solo debe usar una base temporal").containsPattern(BASE_TEMPORAL);
        assertThat(mongo.getConnectionString().getHosts()).as("la prueba no debe usar un MongoDB real")
                .allMatch(servidor -> servidor.startsWith("127.0.0.1:") && !servidor.endsWith(":27017"));
        when(mailSender.createMimeMessage()).thenAnswer(llamada -> new MimeMessage((Session) null));
    }

    @Test
    void enviaElExpedienteSinGuardarlo() throws Exception {
        String antes = enviar("GET", "/estudiantes/T0001/archivos", null).body();

        HttpResponse<String> respuesta = enviar("POST", "/estudiantes/T0001/enviarExpediente", null);

        assertThat(respuesta.statusCode()).isEqualTo(200);
        assertThat(mapper.readTree(respuesta.body()).path("archivo").asString()).isEqualTo("expediente_T0001.pdf");
        verify(mailSender).send(any(MimeMessage.class));
        assertThat(enviar("GET", "/estudiantes/T0001/archivos", null).body()).isEqualTo(antes);
    }

    @Test
    void unFalloDeAutenticacionResponde502() throws Exception {
        doThrow(new MailAuthenticationException("535")).when(mailSender).send(any(MimeMessage.class));

        HttpResponse<String> respuesta = enviar("POST", "/estudiantes/T0001/enviarExpediente", null);

        assertThat(respuesta.statusCode()).isEqualTo(502);
        assertThat(respuesta.body()).contains("CORREO_AUTENTICACION").doesNotContain("535");
    }

    @Test
    void elRegistroPorRestEnviaCorreoAunqueFalleYElDeMcpNoEnvia() throws Exception {
        String argumentos = "{\"boleta\":\"MCPCORREO1\",\"nombre\":\"Temporal Mcp\",\"correo\":\"mcp@tmp.mx\","
                + "\"telefono\":\"9100000001\",\"programaAcademico\":\"TST\"}";
        HttpResponse<String> porMcp = enviar("POST", "/mcp",
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/call\",\"params\":"
                        + "{\"name\":\"registrar_estudiante\",\"arguments\":" + argumentos + "}}");
        assertThat(porMcp.body()).contains("MCPCORREO1", "\"isError\":false");
        verify(mailSender, never()).send(any(MimeMessage.class));

        doThrow(new MailAuthenticationException("535")).when(mailSender).send(any(MimeMessage.class));
        HttpResponse<String> porRest = enviar("POST", "/estudiantes/registrarEstudiante",
                argumentos.replace("MCPCORREO1", "RESTCORREO1").replace("9100000001", "9100000002"));
        assertThat(porRest.statusCode()).isEqualTo(201);
        verify(mailSender).send(any(MimeMessage.class));
        assertThat(enviar("GET", "/estudiantes/RESTCORREO1", null).statusCode()).isEqualTo(200);

        for (String boleta : new String[]{"MCPCORREO1", "RESTCORREO1"}) {
            assertThat(enviar("DELETE", "/estudiantes/eliminarEstudiante/" + boleta, null).statusCode()).isEqualTo(200);
        }
    }

    private HttpResponse<String> enviar(String metodo, String ruta, String json) throws IOException, InterruptedException {
        HttpRequest solicitud = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta))
                .header("Authorization", "Bearer " + (ruta.equals("/mcp") ? tokenMcp : tokenApi))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream")
                .method(metodo, json == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json))
                .build();
        return cliente.send(solicitud, HttpResponse.BodyHandlers.ofString());
    }
}
