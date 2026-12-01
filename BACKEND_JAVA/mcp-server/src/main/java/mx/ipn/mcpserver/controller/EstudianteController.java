package mx.ipn.mcpserver.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.ActualizarEstudianteDTO;
import mx.ipn.mcpserver.dto.EstudianteDTO;
import mx.ipn.mcpserver.dto.RegistrarEstudianteDTO;
import mx.ipn.mcpserver.service.EstudianteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/estudiantes")
@RequiredArgsConstructor //Inyecciòn de dependencias
public class EstudianteController {

    private final EstudianteService estudianteService;

    @GetMapping("/{boleta}")
    public ResponseEntity<EstudianteDTO> consultarEstudiante(
            @PathVariable("boleta") String boleta){
        EstudianteDTO dto = estudianteService.findByBoleta(boleta);
        return ok(dto);
    }

    @PostMapping("/registrarEstudiante")
    public ResponseEntity<EstudianteDTO> registrarEstudiante(
            @Valid
            @RequestBody
            RegistrarEstudianteDTO dto){
        EstudianteDTO estudianteGuardado = estudianteService.registrarEstudiante(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(estudianteGuardado);
    }

    @PatchMapping("/actualizarEstudiante/{boleta}")
    public ResponseEntity<EstudianteDTO> actualizarEstudiante(
            @PathVariable("boleta") String boleta,
            @Valid
            @RequestBody
            ActualizarEstudianteDTO dto){
        return ok(estudianteService.actualizarEstudiante(boleta, dto));
    }

    @DeleteMapping("/eliminarEstudiante/{boleta}")
    public ResponseEntity<EstudianteDTO> eliminarEstudiante(
            @PathVariable("boleta") String boleta){
        return ok(estudianteService.eliminarEstudiante(boleta));
    }
}
