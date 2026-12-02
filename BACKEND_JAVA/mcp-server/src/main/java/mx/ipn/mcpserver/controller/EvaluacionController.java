package mx.ipn.mcpserver.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.EvaluacionesDTO;
import mx.ipn.mcpserver.dto.RegistrarEvaluacionDTO;
import mx.ipn.mcpserver.service.EvaluacionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/evaluaciones")
@RequiredArgsConstructor
@Tag(name = "Evaluaciones", description = "Consulta y registro de evaluaciones.")
public class EvaluacionController {

    private final EvaluacionService evaluacionService;

    //GET /evaluaciones/3?periodo=2026-2
    @Operation(summary = "Consultar las evaluaciones de un estudiante en un periodo",
            description = "Devuelve las evaluaciones guardadas en MongoDB. Si no hay ninguna, la lista llega vacía. "
                    + "Se consulta por el ID interno del estudiante.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de evaluaciones (puede estar vacía)",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = EvaluacionesDTO.class)))),
            @ApiResponse(responseCode = "400", description = "Falta el parámetro periodo (cuerpo de error estándar de Spring)",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = "{\"timestamp\":\"2026-12-01T20:28:52Z\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/evaluaciones/3\"}")))
    })
    @GetMapping("/{estudianteId}")
    public ResponseEntity<List<EvaluacionesDTO>> consultarEvaluaciones(
            @Parameter(description = "ID interno del estudiante (campo id de la consulta de estudiante)", example = "3")
            @PathVariable("estudianteId") Integer estudianteId,
            @Parameter(description = "Periodo en formato YYYY-1 o YYYY-2", example = "2026-2")
            @RequestParam("periodo") String periodo){
        return ok(evaluacionService.findByEstudianteIdAndPeriodo(estudianteId, periodo));
    }

    @Operation(summary = "Registrar una evaluación",
            description = "Inserta un documento nuevo en MongoDB. No modifica evaluaciones existentes ni calcula "
                    + "la calificación final.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Evaluación registrada",
                    content = @Content(schema = @Schema(implementation = EvaluacionesDTO.class))),
            @ApiResponse(responseCode = "400", description = "Algún dato falta o no es válido. Si es una regla de negocio, el cuerpo es problem+json con el campo codigo; si falla la validación del cuerpo, es el error estándar de Spring",
                    content = {
                            @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class)),
                            @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = "{\"timestamp\":\"2026-12-01T20:28:52Z\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/evaluaciones/registrarEvaluacion\"}"))}),
            @ApiResponse(responseCode = "409", description = "Ya existe una evaluación del estudiante para esa materia, periodo e intento",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "500", description = "No se pudo confirmar el registro",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping("/registrarEvaluacion")
    public ResponseEntity<EvaluacionesDTO> registrarEvaluacion(
            @Valid
            @RequestBody
            RegistrarEvaluacionDTO dto){
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(evaluacionService.registrarEvaluacion(dto));
    }
}
