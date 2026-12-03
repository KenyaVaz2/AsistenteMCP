package mx.ipn.mcpserver.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.ActualizarEstudianteDTO;
import mx.ipn.mcpserver.dto.EstudianteDTO;
import mx.ipn.mcpserver.dto.PaginaConsulta;
import mx.ipn.mcpserver.dto.RegistrarEstudianteDTO;
import mx.ipn.mcpserver.service.CorreoService;
import mx.ipn.mcpserver.service.EstudianteService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/estudiantes")
@RequiredArgsConstructor //Inyecciòn de dependencias
@Tag(name = "Estudiantes", description = "Consulta, registro, actualización y baja de estudiantes.")
public class EstudianteController {

    private final EstudianteService estudianteService;
    private final CorreoService correoService;

    @Operation(summary = "Listar estudiantes")
    @GetMapping
    public PagedModel<EstudianteDTO> listar(@ParameterObject @Valid @ModelAttribute PaginaConsulta pagina) {
        return new PagedModel<>(estudianteService.listar(pagina.pageable()));
    }

    @Operation(summary = "Consultar un estudiante por boleta",
            description = "Devuelve los datos del estudiante y el nombre de su programa académico.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estudiante encontrado",
                    content = @Content(schema = @Schema(implementation = EstudianteDTO.class))),
            @ApiResponse(responseCode = "404", description = "No existe un estudiante con esa boleta",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/{boleta}")
    public ResponseEntity<EstudianteDTO> consultarEstudiante(
            @Parameter(description = "Boleta del estudiante", example = "2025000003")
            @PathVariable("boleta") String boleta){
        EstudianteDTO dto = estudianteService.findByBoleta(boleta);
        return ok(dto);
    }

    @Operation(summary = "Registrar un estudiante",
            description = "Crea un estudiante. El programa académico se indica con su clave o con su nombre exacto. "
                    + "La boleta y el teléfono no pueden repetirse. Tras el registro se envía un correo de "
                    + "bienvenida; si el envío falla, el registro se conserva.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Estudiante registrado",
                    content = @Content(schema = @Schema(implementation = EstudianteDTO.class))),
            @ApiResponse(responseCode = "400", description = "Algún dato falta, no es válido o el programa académico es ambiguo. Si es una regla de negocio, el cuerpo es problem+json con el campo codigo; si falla la validación del cuerpo, es el error estándar de Spring",
                    content = {
                            @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class)),
                            @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = "{\"timestamp\":\"2026-12-01T20:28:52Z\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/estudiantes/registrarEstudiante\"}"))}),
            @ApiResponse(responseCode = "404", description = "No existe el programa académico indicado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Ya existe un estudiante con esa boleta o ese teléfono",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping("/registrarEstudiante")
    public ResponseEntity<EstudianteDTO> registrarEstudiante(
            @Valid
            @RequestBody
            RegistrarEstudianteDTO dto){
        EstudianteDTO estudianteGuardado = estudianteService.registrarEstudiante(dto);
        //Solo el registro REST envia correo; la tool MCP usa el Service directamente
        correoService.enviarBienvenida(estudianteGuardado);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(estudianteGuardado);
    }

    @Operation(summary = "Actualizar un estudiante",
            description = "Actualización parcial: solo se modifican los campos enviados. La boleta no cambia. "
                    + "Debe enviarse al menos un campo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estudiante actualizado",
                    content = @Content(schema = @Schema(implementation = EstudianteDTO.class))),
            @ApiResponse(responseCode = "400", description = "No se envió ningún campo, algún dato no es válido o el programa académico es ambiguo. Si es una regla de negocio, el cuerpo es problem+json con el campo codigo; si falla la validación del cuerpo, es el error estándar de Spring",
                    content = {
                            @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class)),
                            @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = "{\"timestamp\":\"2026-12-01T20:28:52Z\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/estudiantes/actualizarEstudiante/2025000003\"}"))}),
            @ApiResponse(responseCode = "404", description = "No existe el estudiante o el programa académico indicado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Otro estudiante ya usa ese teléfono",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PatchMapping("/actualizarEstudiante/{boleta}")
    public ResponseEntity<EstudianteDTO> actualizarEstudiante(
            @Parameter(description = "Boleta del estudiante a actualizar", example = "2025000003")
            @PathVariable("boleta") String boleta,
            @Valid
            @RequestBody
            ActualizarEstudianteDTO dto){
        return ok(estudianteService.actualizarEstudiante(boleta, dto));
    }

    @Operation(summary = "Eliminar un estudiante",
            description = "Elimina un estudiante que no tenga información relacionada. No borra inscripciones "
                    + "ni documentos de MongoDB. Devuelve los datos del estudiante eliminado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estudiante eliminado",
                    content = @Content(schema = @Schema(implementation = EstudianteDTO.class))),
            @ApiResponse(responseCode = "400", description = "La boleta falta, es demasiado larga o tiene caracteres no válidos",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "No existe un estudiante con esa boleta",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "El estudiante tiene información relacionada y no puede eliminarse",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "500", description = "No fue posible confirmar la eliminación",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @DeleteMapping("/eliminarEstudiante/{boleta}")
    public ResponseEntity<EstudianteDTO> eliminarEstudiante(
            @Parameter(description = "Boleta del estudiante a eliminar", example = "2025000003")
            @PathVariable("boleta") String boleta){
        return ok(estudianteService.eliminarEstudiante(boleta));
    }
}
