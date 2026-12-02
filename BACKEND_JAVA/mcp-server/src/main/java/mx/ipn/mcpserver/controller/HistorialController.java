package mx.ipn.mcpserver.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.HistorialDTO;
import mx.ipn.mcpserver.service.HistorialService;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/historial")
@RequiredArgsConstructor
@Tag(name = "Historial académico", description = "Historial por periodos de un estudiante.")
public class HistorialController {

    private final HistorialService historialService;

    @Operation(summary = "Consultar el historial académico",
            description = "Devuelve los periodos cursados y las materias de cada periodo. Se consulta por el ID interno del estudiante.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historial del estudiante",
                    content = @Content(schema = @Schema(implementation = HistorialDTO.class))),
            @ApiResponse(responseCode = "404", description = "No existe historial académico para ese estudiante",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/{estudianteId}")
    public ResponseEntity<HistorialDTO> consultarHistorial(
            @Parameter(description = "ID interno del estudiante (campo id de la consulta de estudiante)", example = "3")
            @PathVariable("estudianteId") Integer estudianteId){
        return ok(historialService.findByEstudianteId(estudianteId));
    }
}
