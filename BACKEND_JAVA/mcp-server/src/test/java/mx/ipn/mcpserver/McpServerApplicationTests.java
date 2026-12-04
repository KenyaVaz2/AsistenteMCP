package mx.ipn.mcpserver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba de integracion. Requiere YugabyteDB y MongoDB disponibles. Solo hace
 * consultas y llamadas que se rechazan antes de escribir.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class McpServerApplicationTests {

    @Value("${local.server.port}")
    private int puerto;
    @Value("${MCP_AUTH_TOKEN}")
    private String token;

    @Value("${spring.mail.host}")
    private String servidorDeCorreo;

    @Test
    void lasPruebasNoUsanElServidorDeCorreoReal() {
        assertThat(servidorDeCorreo).isEqualTo("localhost");
    }

    @Test
    void publicaLasTreceTools() throws Exception {
        String respuesta = mcp("tools/list", "{}");

        assertThat(respuesta).contains(
                "consultar_estudiante", "consultar_historial", "consultar_expediente", "consultar_profesor",
                "consultar_materia", "consultar_grupo", "consultar_horario_estudiante", "consultar_evaluaciones",
                "consultar_carga_academica", "registrar_estudiante", "actualizar_estudiante",
                "eliminar_estudiante", "registrar_evaluacion");
    }

    @Test
    void consultaHibridaUsaMysqlYMongo() throws Exception {
        String respuesta = llamar("consultar_expediente", "{\"boleta\":\"2025000003\"}");

        assertThat(respuesta).contains("\\\"estudiante\\\"", "\\\"historial\\\"", "\"isError\":false");
    }

    @Test
    void consultaSinResultadoDevuelveContenidoVacio() throws Exception {
        assertThat(llamar("consultar_estudiante", "{\"boleta\":\"NO_EXISTE\"}")).contains("\"content\":[]");
    }

    @Test
    void validaTambienLasLlamadasMcp() throws Exception {
        assertThat(llamar("consultar_estudiante", "{}")).contains("\"isError\":true");
        assertThat(llamar("actualizar_estudiante", "{\"boleta\":\"2025000003\"}"))
                .contains("SIN_CAMPOS", "\"isError\":false");
    }

    private String llamar(String tool, String argumentos) throws IOException, InterruptedException {
        return mcp("tools/call", "{\"name\":\"" + tool + "\",\"arguments\":" + argumentos + "}");
    }

    private String mcp(String metodo, String parametros) throws IOException, InterruptedException {
        HttpRequest solicitud = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + "/mcp"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json, text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"" + metodo + "\",\"params\":" + parametros + "}"))
                .build();
        try (HttpClient cliente = HttpClient.newHttpClient()) {
            return cliente.send(solicitud, HttpResponse.BodyHandlers.ofString()).body();
        }
    }
}
