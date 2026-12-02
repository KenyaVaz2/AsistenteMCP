package mx.ipn.mcpserver.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.HorarioEstudianteDTO;
import mx.ipn.mcpserver.service.HorarioService;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/horarios")
@RequiredArgsConstructor
@Tag(name = "Horarios", description = "Horario de un estudiante por periodo.")
public class HorarioController {

    private final HorarioService horarioService;

    //GET /horarios/2025000003?periodo=2026-2
    @Operation(summary = "Consultar el horario de un estudiante",
            description = "Devuelve los bloques de horario de las inscripciones activas del estudiante en el periodo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Horario del estudiante",
                    content = @Content(schema = @Schema(implementation = HorarioEstudianteDTO.class))),
            @ApiResponse(responseCode = "400", description = "Falta el parámetro periodo (cuerpo de error estándar de Spring)",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = "{\"timestamp\":\"2026-12-01T20:28:52Z\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/horarios/2025000003\"}"))),
            @ApiResponse(responseCode = "404", description = "No existe un estudiante con esa boleta",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/{boleta}")
    public ResponseEntity<HorarioEstudianteDTO> consultarHorario(
            @Parameter(description = "Boleta del estudiante", example = "2025000003")
            @PathVariable("boleta") String boleta,
            @Parameter(description = "Periodo en formato YYYY-1 o YYYY-2", example = "2026-2")
            @RequestParam("periodo") String periodo){
        return ok(horarioService.findByBoletaAndPeriodo(boleta, periodo));
    }
}
