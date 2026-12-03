package mx.ipn.mcpserver.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.GuardarProgramaAcademicoDTO;
import mx.ipn.mcpserver.dto.PaginaConsulta;
import mx.ipn.mcpserver.dto.ProgramaAcademicoDTO;
import mx.ipn.mcpserver.service.ProgramaAcademicoService;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/programas-academicos")
@RequiredArgsConstructor
@Tag(name = "Programas académicos", description = "Consulta, alta, actualización y baja de programas académicos.")
public class ProgramaAcademicoController {

    private final ProgramaAcademicoService programaAcademicoService;

    @Operation(summary = "Listar programas académicos")
    @GetMapping
    public PagedModel<ProgramaAcademicoDTO> listar(@ParameterObject @Valid @ModelAttribute PaginaConsulta pagina) {
        return new PagedModel<>(programaAcademicoService.listar(pagina.pageable()));
    }

    @Operation(summary = "Consultar un programa académico por clave")
    @GetMapping("/{clave}")
    public ProgramaAcademicoDTO consultar(@PathVariable String clave) {
        return programaAcademicoService.findByClave(clave);
    }

    @Operation(summary = "Registrar un programa académico")
    @ApiResponse(responseCode = "201", description = "Registro creado")
    @PostMapping
    public ResponseEntity<ProgramaAcademicoDTO> registrar(@RequestBody GuardarProgramaAcademicoDTO datos) {
        ProgramaAcademicoDTO creado = programaAcademicoService.registrar(datos);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .pathSegment("{identificador}")
                .encode()
                .buildAndExpand(creado.clave())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @Operation(summary = "Actualizar un programa académico", description = "El identificador del cuerpo debe coincidir con la URL.")
    @PutMapping("/{clave}")
    public ProgramaAcademicoDTO actualizar(@PathVariable String clave,
            @RequestBody GuardarProgramaAcademicoDTO datos) {
        return programaAcademicoService.actualizar(clave, datos);
    }

    @Operation(summary = "Eliminar un programa académico sin dependencias")
    @ApiResponse(responseCode = "409", description = "El registro tiene información relacionada")
    @DeleteMapping("/{clave}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable String clave) {
        programaAcademicoService.eliminar(clave);
    }
}
