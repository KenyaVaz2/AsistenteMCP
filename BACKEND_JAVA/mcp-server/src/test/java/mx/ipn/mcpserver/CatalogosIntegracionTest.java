package mx.ipn.mcpserver;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "CATALOGOS_IT", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogosIntegracionTest {

    @Value("${local.server.port}")
    private int puerto;
    @Value("${API_AUTH_TOKEN}")
    private String tokenAcademico;
    @Value("${MCP_AUTH_TOKEN}")
    private String tokenMcp;

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void protegeLecturasEscriturasYTransporteMcp() throws Exception {
        for (String ruta : List.of("/estudiantes", "/profesores", "/materias", "/grupos",
                "/programas-academicos", "/estudiantes/2025000003/archivos", "/mcp")) {
            HttpResponse<String> respuesta = enviar("GET", ruta, null, null);
            assertThat(respuesta.statusCode()).as(ruta).isEqualTo(401);
            assertThat(respuesta.headers().firstValue("WWW-Authenticate"))
                    .hasValueSatisfying(valor -> assertThat(valor).startsWith("Bearer"));
        }

        assertThat(enviar("POST", "/profesores", "{}", "credencial-invalida").statusCode()).isEqualTo(401);
        assertThat(enviar("GET", "/estudiantes", null, tokenMcp).statusCode()).isEqualTo(403);
        assertThat(enviar("POST", "/mcp", "{}", tokenAcademico).statusCode()).isEqualTo(403);
    }

    @Test
    void listaLasCincoEntidadesConPaginacion() throws Exception {
        for (String ruta : List.of("/estudiantes", "/profesores", "/materias", "/grupos", "/programas-academicos")) {
            JsonNode pagina = verificar("GET", ruta + "?pagina=0&tamano=1", null, 200);
            assertThat(pagina.path("content").size()).as(ruta).isEqualTo(1);
            assertThat(pagina.at("/page/size").asInt()).isEqualTo(1);
            assertThat(pagina.at("/page/totalElements").asInt()).isPositive();
        }
        verificar("GET", "/estudiantes?tamano=101", null, 400);
        verificar("GET", "/estudiantes?pagina=2147483647&tamano=100", null, 400);
    }

    @Test
    void programaYMateriaRespetanSuRelacionYLaClave() throws Exception {
        String clave = claveTemporal();
        String programa = "/programas-academicos/" + clave;
        String materia = "/materias/" + clave;
        String datosPrograma = """
                {"clave":"%s","nombre":"Programa temporal","creditosTotales":300}
                """.formatted(clave);
        JsonNode creado = verificar("POST", "/programas-academicos", datosPrograma, 201);

        try {
            int programaId = creado.path("id").asInt();
            String datosMateria = """
                    {"clave":"%s","nombre":"Materia temporal","creditos":8,"semestre":2,"programaAcademicoId":%d}
                    """;
            verificar("POST", "/programas-academicos", datosPrograma, 409);
            verificar("POST", "/materias", datosMateria.formatted(clave, Integer.MAX_VALUE), 404);
            verificar("POST", "/materias", datosMateria.formatted(clave, programaId), 201);
            verificar("DELETE", programa, null, 409);

            verificar("PUT", materia, datosMateria.formatted(clave + "-OTRA", programaId), 400);
            verificar("PUT", materia, datosMateria.formatted(clave, programaId).replace("\"creditos\":8", "\"creditos\":9"), 200);
            verificar("PUT", programa, datosPrograma.replace("Programa temporal", "Programa actualizado"), 200);
            JsonNode actual = verificar("GET", materia, null, 200);
            assertThat(actual.path("creditos").asInt()).isEqualTo(9);
            assertThat(actual.path("programaAcademico").asString()).isEqualTo("Programa actualizado");
            assertThat(actual.path("programaAcademicoId").asInt()).isEqualTo(programaId);

            verificar("DELETE", materia, null, 204);
            verificar("DELETE", programa, null, 204);
            verificar("GET", programa, null, 404);
        } finally {
            enviar("DELETE", materia, null, tokenAcademico);
            enviar("DELETE", programa, null, tokenAcademico);
        }
    }

    @Test
    void profesorTieneContactosUnicosYGrupoTieneClaveUnicaPorPeriodo() throws Exception {
        String clave = claveTemporal();
        String profesor = "/profesores/" + clave;
        String grupo = "/grupos/" + clave + "?periodo=2026-2";
        String telefono = Long.toUnsignedString(UUID.randomUUID().getLeastSignificantBits());
        String datosProfesor = """
                {"numeroEmpleado":"%s","nombre":"Profesor temporal","correo":"%s@ejemplo.test","telefono":"%s"}
                """.formatted(clave, clave, telefono);
        String datosGrupo = """
                {"claveGrupo":"%s","periodo":"2026-2","semestre":2}
                """.formatted(clave);
        try {
            verificar("POST", "/profesores", datosProfesor, 201);
            verificar("POST", "/profesores", datosProfesor.replace(clave, "OTRO-" + clave), 409);
            verificar("PUT", profesor, datosProfesor.replace("Profesor temporal", "Profesora actualizada"), 200);
            assertThat(verificar("GET", profesor, null, 200).path("nombre").asString()).isEqualTo("Profesora actualizada");

            verificar("POST", "/grupos", datosGrupo.replace("2026-2", "2026-3"), 400);
            HttpResponse<String> grupoCreado = enviar("POST", "/grupos", datosGrupo, tokenAcademico);
            assertThat(grupoCreado.statusCode()).isEqualTo(201);
            assertThat(grupoCreado.headers().firstValue("Location")).contains("http://localhost:" + puerto + grupo);
            verificar("POST", "/grupos", datosGrupo, 409);
            verificar("PUT", grupo, datosGrupo.replace("\"semestre\":2", "\"semestre\":3"), 200);
            assertThat(verificar("GET", grupo, null, 200).path("semestre").asInt()).isEqualTo(3);

            verificar("DELETE", grupo, null, 204);
            verificar("DELETE", profesor, null, 204);
        } finally {
            enviar("DELETE", grupo, null, tokenAcademico);
            enviar("DELETE", profesor, null, tokenAcademico);
        }
    }

    private String claveTemporal() {
        return "TEST-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private JsonNode verificar(String metodo, String ruta, String cuerpo, int estado) throws Exception {
        HttpResponse<String> respuesta = enviar(metodo, ruta, cuerpo, tokenAcademico);
        assertThat(respuesta.statusCode()).as("%s %s: %s", metodo, ruta, respuesta.body()).isEqualTo(estado);
        return json.readTree(respuesta.body());
    }

    private HttpResponse<String> enviar(String metodo, String ruta, String cuerpo, String token) throws Exception {
        HttpRequest.Builder solicitud = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta))
                .header("Content-Type", "application/json");
        if (token != null) {
            solicitud.header("Authorization", "Bearer " + token);
        }
        solicitud.method(metodo, cuerpo == null
                ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(cuerpo));
        try (HttpClient cliente = HttpClient.newHttpClient()) {
            return cliente.send(solicitud.build(), HttpResponse.BodyHandlers.ofString());
        }
    }
}
