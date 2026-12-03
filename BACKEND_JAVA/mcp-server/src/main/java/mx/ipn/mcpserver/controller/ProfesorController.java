package mx.ipn.mcpserver.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.GuardarProfesorDTO;
import mx.ipn.mcpserver.dto.ProfesorDTO;
import mx.ipn.mcpserver.dto.PaginaConsulta;
import mx.ipn.mcpserver.service.ProfesorService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/profesores")
@RequiredArgsConstructor
@Tag(name = "Profesores", description = "Consulta de profesores.")
public class ProfesorController {

    private final ProfesorService profesorService;

    @Operation(summary = "Listar profesores")
    @GetMapping
    public PagedModel<ProfesorDTO> listar(@ParameterObject @Valid @ModelAttribute PaginaConsulta pagina) {
        return new PagedModel<>(profesorService.listar(pagina.pageable()));
    }

    @Operation(summary = "Registrar un profesor")
    @ApiResponse(responseCode = "201", description = "Registro creado")
    @PostMapping
    public ResponseEntity<ProfesorDTO> registrar(@RequestBody GuardarProfesorDTO datos) {
        ProfesorDTO creado = profesorService.registrar(datos);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment("{identificador}")
                .encode()
                .buildAndExpand(creado.getNumeroEmpleado())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @Operation(summary = "Actualizar un profesor", description = "El identificador del cuerpo debe coincidir con la URL.")
    @PutMapping("/{numeroEmpleado}")
    public ProfesorDTO actualizar(@PathVariable String numeroEmpleado,
            @RequestBody GuardarProfesorDTO datos) {
        return profesorService.actualizar(numeroEmpleado, datos);
    }

    @Operation(summary = "Eliminar un profesor sin dependencias")
    @ApiResponse(responseCode = "409", description = "El registro tiene información relacionada")
    @DeleteMapping("/{numeroEmpleado}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable String numeroEmpleado) {
        profesorService.eliminar(numeroEmpleado);
    }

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
