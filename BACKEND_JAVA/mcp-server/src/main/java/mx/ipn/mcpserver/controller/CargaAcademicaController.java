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
import mx.ipn.mcpserver.dto.CargaAcademicaDTO;
import mx.ipn.mcpserver.service.CargaAcademicaService;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/cargaAcademica")
@RequiredArgsConstructor
@Tag(name = "Carga académica", description = "Materias inscritas por un estudiante en un periodo.")
public class CargaAcademicaController {

    private final CargaAcademicaService cargaAcademicaService;

    //GET /cargaAcademica/2025000003?periodo=2026-2
    @Operation(summary = "Consultar la carga académica de un estudiante",
            description = "Devuelve las materias inscritas por el estudiante en el periodo, con su profesor, intento y evaluaciones.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Carga académica del estudiante",
                    content = @Content(schema = @Schema(implementation = CargaAcademicaDTO.class))),
            @ApiResponse(responseCode = "400", description = "Falta el parámetro periodo (cuerpo de error estándar de Spring)",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = "{\"timestamp\":\"2026-12-01T20:28:52Z\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/cargaAcademica/2025000003\"}"))),
            @ApiResponse(responseCode = "404", description = "No existe un estudiante con esa boleta",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/{boleta}")
    public ResponseEntity<CargaAcademicaDTO> consultarCargaAcademica(
            @Parameter(description = "Boleta del estudiante", example = "2025000003")
            @PathVariable("boleta") String boleta,
            @Parameter(description = "Periodo en formato YYYY-1 o YYYY-2", example = "2026-2")
            @RequestParam("periodo") String periodo){
        return ok(cargaAcademicaService.findByBoletaAndPeriodo(boleta, periodo));
    }
}
