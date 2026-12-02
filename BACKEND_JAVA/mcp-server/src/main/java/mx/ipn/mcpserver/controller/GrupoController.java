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
import mx.ipn.mcpserver.dto.GrupoDTO;
import mx.ipn.mcpserver.service.GrupoService;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/grupos")
@RequiredArgsConstructor
@Tag(name = "Grupos", description = "Consulta de grupos y sus materias por periodo.")
public class GrupoController {

    private final GrupoService grupoService;

    //GET /grupos/3CM1?periodo=2026-2
    @Operation(summary = "Consultar un grupo por clave y periodo",
            description = "Devuelve el grupo con sus materias, profesores y cupo.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Grupo encontrado",
                    content = @Content(schema = @Schema(implementation = GrupoDTO.class))),
            @ApiResponse(responseCode = "400", description = "Falta el parámetro periodo (cuerpo de error estándar de Spring)",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = "{\"timestamp\":\"2026-12-01T20:28:52Z\",\"status\":400,\"error\":\"Bad Request\",\"path\":\"/grupos/3CM1\"}"))),
            @ApiResponse(responseCode = "404", description = "No existe el grupo en ese periodo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/{claveGrupo}")
    public ResponseEntity<GrupoDTO> consultarGrupo(
            @Parameter(description = "Clave del grupo", example = "3CM1")
            @PathVariable("claveGrupo") String claveGrupo,
            @Parameter(description = "Periodo en formato YYYY-1 o YYYY-2", example = "2026-2")
            @RequestParam("periodo") String periodo){
        return ok(grupoService.findByClaveGrupoAndPeriodo(claveGrupo, periodo));
    }
}
