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
import mx.ipn.mcpserver.dto.GuardarMateriaDTO;
import mx.ipn.mcpserver.dto.MateriaDTO;
import mx.ipn.mcpserver.dto.PaginaConsulta;
import mx.ipn.mcpserver.service.MateriaService;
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
@RequestMapping("/materias")
@RequiredArgsConstructor
@Tag(name = "Materias", description = "Consulta de materias.")
public class MateriaController {

    private final MateriaService materiaService;

    @Operation(summary = "Listar materias")
    @GetMapping
    public PagedModel<MateriaDTO> listar(@ParameterObject @Valid @ModelAttribute PaginaConsulta pagina) {
        return new PagedModel<>(materiaService.listar(pagina.pageable()));
    }

    @Operation(summary = "Registrar una materia")
    @ApiResponse(responseCode = "201", description = "Registro creado")
    @PostMapping
    public ResponseEntity<MateriaDTO> registrar(@RequestBody GuardarMateriaDTO datos) {
        MateriaDTO creado = materiaService.registrar(datos);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment("{identificador}")
                .encode()
                .buildAndExpand(creado.getClave())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @Operation(summary = "Actualizar una materia", description = "El identificador del cuerpo debe coincidir con la URL.")
    @PutMapping("/{clave}")
    public MateriaDTO actualizar(@PathVariable String clave,
            @RequestBody GuardarMateriaDTO datos) {
        return materiaService.actualizar(clave, datos);
    }

    @Operation(summary = "Eliminar una materia sin dependencias")
    @ApiResponse(responseCode = "409", description = "El registro tiene información relacionada")
    @DeleteMapping("/{clave}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable String clave) {
        materiaService.eliminar(clave);
    }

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
