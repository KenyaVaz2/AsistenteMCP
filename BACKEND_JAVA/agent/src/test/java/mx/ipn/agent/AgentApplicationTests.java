package mx.ipn.agent;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

//El contexto arranca aunque Ollama y el MCP Server esten apagados
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "API_AUTH_TOKEN=token-academico-de-prueba")
class AgentApplicationTests {

    @Value("${local.server.port}")
    private int puerto;

    @Test
    void protegeChatYDiagnosticoYAdmiteElTokenAcademico() throws Exception {
        try (HttpClient cliente = HttpClient.newHttpClient()) {
            HttpRequest chat = solicitud("/chat").header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"message\":\"hola\"}")).build();
            HttpRequest diagnostico = solicitud("/test/mcp/tools").GET().build();
            HttpRequest acceso = solicitud("/chat/acceso")
                    .header("Authorization", "Bearer token-academico-de-prueba").GET().build();
            assertThat(cliente.send(chat, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(401);
            assertThat(cliente.send(diagnostico, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(401);
            assertThat(cliente.send(acceso, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(204);
        }
    }

    @Test
    void permiteAuthorizationDesdeVite() throws Exception {
        HttpRequest preflight = solicitud("/chat")
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "content-type, authorization")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build();
        try (HttpClient cliente = HttpClient.newHttpClient()) {
            HttpResponse<Void> respuesta = cliente.send(preflight, HttpResponse.BodyHandlers.discarding());
            assertThat(respuesta.statusCode()).isEqualTo(200);
            assertThat(respuesta.headers().firstValue("Access-Control-Allow-Headers"))
                    .hasValueSatisfying(valor -> assertThat(valor).containsIgnoringCase("authorization"));
        }
    }

    @Test
    void lasRespuestas401LlevanCabecerasCors() throws Exception {
        HttpRequest sinToken = solicitud("/chat/acceso").header("Origin", "http://localhost:5173").GET().build();
        try (HttpClient cliente = HttpClient.newHttpClient()) {
            HttpResponse<Void> respuesta = cliente.send(sinToken, HttpResponse.BodyHandlers.discarding());
            assertThat(respuesta.statusCode()).isEqualTo(401);
            assertThat(respuesta.headers().firstValue("Access-Control-Allow-Origin"))
                    .hasValue("http://localhost:5173");
        }
    }

    @Test
    void laAdministracionDeOllamaRequiereTokenYSoloAceptaTuneles() throws Exception {
        String bearer = "Bearer token-academico-de-prueba";
        try (HttpClient cliente = HttpClient.newHttpClient()) {
            HttpRequest estadoSinToken = solicitud("/admin/ollama").GET().build();
            HttpRequest cambioSinToken = solicitud("/admin/ollama").header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"url\":\"https://a.trycloudflare.com\"}")).build();
            HttpRequest urlAjena = solicitud("/admin/ollama").header("Authorization", bearer)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"url\":\"https://evil.com\"}")).build();
            HttpRequest estado = solicitud("/admin/ollama").header("Authorization", bearer).GET().build();
            assertThat(cliente.send(estadoSinToken, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(401);
            assertThat(cliente.send(cambioSinToken, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(401);
            assertThat(cliente.send(urlAjena, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(400);
            HttpResponse<String> respuesta = cliente.send(estado, HttpResponse.BodyHandlers.ofString());
            assertThat(respuesta.statusCode()).isEqualTo(200);
            assertThat(respuesta.body()).contains("\"model\"").contains("\"url\"");
        }
    }

    private HttpRequest.Builder solicitud(String ruta) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta));
    }

}
