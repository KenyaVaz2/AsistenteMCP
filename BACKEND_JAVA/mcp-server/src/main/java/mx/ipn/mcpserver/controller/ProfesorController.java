package mx.ipn.mcpserver.controller;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.ProfesorDTO;
import mx.ipn.mcpserver.service.ProfesorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/profesores")
@RequiredArgsConstructor
public class ProfesorController {

    private final ProfesorService profesorService;

    @GetMapping("/{numeroEmpleado}")
    public ResponseEntity<ProfesorDTO> consultarProfesor(
            @PathVariable("numeroEmpleado") String numeroEmpleado){
        return ok(profesorService.findByNumeroEmpleado(numeroEmpleado));
    }
}
