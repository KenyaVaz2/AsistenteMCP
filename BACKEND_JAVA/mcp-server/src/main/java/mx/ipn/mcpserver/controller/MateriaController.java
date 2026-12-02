package mx.ipn.mcpserver.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.MateriaDTO;
import mx.ipn.mcpserver.service.MateriaService;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/materias")
@RequiredArgsConstructor
@Tag(name = "Materias", description = "Consulta de materias.")
public class MateriaController {

    private final MateriaService materiaService;

    @Operation(summary = "Consultar una materia por clave",
            description = "Devuelve la materia con sus créditos, semestre y programa académico.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Materia encontrada",
                    content = @Content(schema = @Schema(implementation = MateriaDTO.class))),
            @ApiResponse(responseCode = "404", description = "No existe una materia con esa clave",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/{clave}")
    public ResponseEntity<MateriaDTO> consultarMateria(
            @Parameter(description = "Clave de la materia", example = "ISC101")
            @PathVariable("clave") String clave){
        return ok(materiaService.findByClave(clave));
    }
}
