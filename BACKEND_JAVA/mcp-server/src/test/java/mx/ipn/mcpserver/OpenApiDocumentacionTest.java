package mx.ipn.mcpserver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba de integracion de la documentacion OpenAPI y Swagger UI. Solo hace
 * peticiones GET: no escribe en YugabyteDB ni en MongoDB.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OpenApiDocumentacionTest {

    @Value("${local.server.port}")
    private int puerto;

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void laEspecificacionOpenApiTraeTituloYVersion() throws Exception {
        JsonNode info = documentacion().path("info");

        assertThat(info.path("title").asString()).isEqualTo("AsistenteMCP - API REST Académica");
        assertThat(info.path("version").asString()).isEqualTo("1.0.0");
        assertThat(info.path("description").asString()).contains("información académica");
    }

    @Test
    void documentaTodosLosEndpointsRestYNoElEndpointMcp() throws Exception {
        JsonNode paths = documentacion().path("paths");

        assertThat(operaciones(paths)).containsExactlyInAnyOrder(
                "GET /estudiantes/{boleta}",
                "GET /estudiantes",
                "POST /estudiantes/registrarEstudiante",
                "PATCH /estudiantes/actualizarEstudiante/{boleta}",
                "DELETE /estudiantes/eliminarEstudiante/{boleta}",
                "GET /profesores/{numeroEmpleado}",
                "GET /profesores",
                "POST /profesores",
                "PUT /profesores/{numeroEmpleado}",
                "DELETE /profesores/{numeroEmpleado}",
                "GET /materias/{clave}",
                "GET /materias",
                "POST /materias",
                "PUT /materias/{clave}",
                "DELETE /materias/{clave}",
                "GET /grupos/{claveGrupo}",
                "GET /grupos",
                "POST /grupos",
                "PUT /grupos/{claveGrupo}",
                "DELETE /grupos/{claveGrupo}",
                "GET /programas-academicos/{clave}",
                "GET /programas-academicos",
                "POST /programas-academicos",
                "PUT /programas-academicos/{clave}",
                "DELETE /programas-academicos/{clave}",
                "GET /horarios/{boleta}",
                "GET /cargaAcademica/{boleta}",
                "GET /historial/{estudianteId}",
                "GET /expedientes/{boleta}",
                "GET /evaluaciones/{estudianteId}",
                "POST /evaluaciones/registrarEvaluacion",
                "POST /estudiantes/{boleta}/archivos",
                "GET /estudiantes/{boleta}/archivos",
                "GET /estudiantes/{boleta}/archivos/{id}/descargar",
                "DELETE /estudiantes/{boleta}/archivos/{id}",
                "GET /estudiantes/{boleta}/reporte",
                "POST /estudiantes/{boleta}/reporte/guardar",
                "POST /estudiantes/{boleta}/enviarExpediente");
        assertThat(paths.propertyNames()).doesNotContain("/mcp");
    }

    @Test
    void documentaLaAutenticacionBearer() throws Exception {
        JsonNode documento = documentacion();
        assertThat(documento.at("/components/securitySchemes/API_AUTH_TOKEN/scheme").asString()).isEqualTo("bearer");
        assertThat(documento.at("/security/0/API_AUTH_TOKEN").isArray()).isTrue();
        assertThat(documento.at("/paths/~1estudiantes/get/responses/401").isObject()).isTrue();
    }

    @Test
    void cadaOperacionTieneResumenGrupoYRespuestas() throws Exception {
        JsonNode paths = documentacion().path("paths");

        for (JsonNode ruta : paths.values()) {
            for (JsonNode operacion : ruta.values()) {
                assertThat(operacion.path("summary").asString()).isNotBlank();
                assertThat(operacion.path("tags")).isNotEmpty();
                assertThat(operacion.path("responses").size()).isGreaterThanOrEqualTo(2);
            }
        }
    }

    @Test
    void swaggerUiEstaDisponible() throws Exception {
        HttpResponse<String> respuesta = get("/swagger-ui/index.html");

        assertThat(respuesta.statusCode()).isEqualTo(200);
        assertThat(respuesta.body()).containsIgnoringCase("swagger");
    }

    private JsonNode documentacion() throws Exception {
        HttpResponse<String> respuesta = get("/v3/api-docs");
        assertThat(respuesta.statusCode()).isEqualTo(200);
        return mapper.readTree(respuesta.body());
    }

    private List<String> operaciones(JsonNode paths) {
        List<String> resultado = new ArrayList<>();
        paths.properties().forEach(ruta -> ruta.getValue().propertyNames()
                .forEach(metodo -> resultado.add(metodo.toUpperCase() + " " + ruta.getKey())));
        return resultado;
    }

    private HttpResponse<String> get(String ruta) throws Exception {
        HttpRequest solicitud = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta)).GET().build();
        try (HttpClient cliente = HttpClient.newHttpClient()) {
            return cliente.send(solicitud, HttpResponse.BodyHandlers.ofString());
        }
    }
}
