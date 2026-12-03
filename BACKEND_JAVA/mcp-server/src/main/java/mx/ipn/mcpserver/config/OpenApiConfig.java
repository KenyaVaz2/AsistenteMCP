package mx.ipn.mcpserver.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/** Informacion general de la documentacion OpenAPI y orden de los grupos en Swagger UI. */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA_BEARER = "API_AUTH_TOKEN";

    @Bean
    public OpenApiCustomizer documentarAccesoRequerido() {
        return api -> api.getPaths().values().forEach(ruta -> ruta.readOperations().forEach(operacion ->
                operacion.getResponses().addApiResponse("401",
                        new ApiResponse().description("Se requiere un token académico válido."))));
    }

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes(ESQUEMA_BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .description("Token configurado en API_AUTH_TOKEN.")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_BEARER))
                .info(new Info()
                        .title("AsistenteMCP - API REST Académica")
                        .version("1.0.0")
                        .description("API REST para la consulta y gestión de información académica de estudiantes, "
                                + "profesores, materias, grupos, horarios y demás funcionalidades existentes."))
                .tags(List.of(
                        new Tag().name("Estudiantes").description("Consulta, registro, actualización y baja de estudiantes."),
                        new Tag().name("Profesores").description("Gestión de profesores."),
                        new Tag().name("Materias").description("Gestión de materias."),
                        new Tag().name("Grupos").description("Gestión de grupos por periodo y consulta de sus materias."),
                        new Tag().name("Programas académicos").description("Gestión de programas académicos."),
                        new Tag().name("Horarios").description("Horario de un estudiante por periodo."),
                        new Tag().name("Carga académica").description("Materias inscritas por un estudiante en un periodo."),
                        new Tag().name("Historial académico").description("Historial por periodos de un estudiante."),
                        new Tag().name("Expedientes").description("Datos del estudiante junto con su historial."),
                        new Tag().name("Evaluaciones").description("Consulta y registro de evaluaciones."),
                        new Tag().name("Archivos").description("Subida, consulta, descarga y eliminación de archivos de un estudiante."),
                        new Tag().name("Reportes").description("Expediente académico de un estudiante en PDF."),
                        new Tag().name("Correo").description("Envío del expediente académico por correo.")));
    }
}
