package mx.ipn.mcpserver.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.ProfesorDTO;
import mx.ipn.mcpserver.service.ProfesorService;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/profesores")
@RequiredArgsConstructor
@Tag(name = "Profesores", description = "Consulta de profesores.")
public class ProfesorController {

    private final ProfesorService profesorService;

    @Operation(summary = "Consultar un profesor por número de empleado",
            description = "Devuelve los datos de contacto del profesor.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profesor encontrado",
                    content = @Content(schema = @Schema(implementation = ProfesorDTO.class))),
            @ApiResponse(responseCode = "404", description = "No existe un profesor con ese número de empleado",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @GetMapping("/{numeroEmpleado}")
    public ResponseEntity<ProfesorDTO> consultarProfesor(
            @Parameter(description = "Número de empleado del profesor", example = "EMP001")
            @PathVariable("numeroEmpleado") String numeroEmpleado){
        return ok(profesorService.findByNumeroEmpleado(numeroEmpleado));
    }
}
