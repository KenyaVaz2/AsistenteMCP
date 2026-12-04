package mx.ipn.mcpserver.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.ExpedienteDTO;
import mx.ipn.mcpserver.service.ExpedienteService;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/expedientes")
@RequiredArgsConstructor
@Tag(name = "Expedientes", description = "Datos del estudiante junto con su historial.")
public class ExpedienteController {

    private final ExpedienteService expedienteService;

    @Operation(summary = "Consultar el expediente de un estudiante",
            description = "Combina los datos del estudiante (base de datos relacional) con su historial (base de datos documental). El historial se omite si aún no existe.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expediente del estudiante",
                    content = @Content(schema = @Schema(implementation = ExpedienteDTO.class))),
            @ApiResponse(responseCode = "404", description = "No existe un estudiante con esa boleta",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/{boleta}")
    public ResponseEntity<ExpedienteDTO> consultarExpediente(
            @Parameter(description = "Boleta del estudiante", example = "2025000003")
            @PathVariable("boleta") String boleta){
        return ok(expedienteService.findByBoleta(boleta));
    }
}
