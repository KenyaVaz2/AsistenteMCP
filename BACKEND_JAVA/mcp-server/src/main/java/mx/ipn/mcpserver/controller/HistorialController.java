package mx.ipn.mcpserver.controller;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.HistorialDTO;
import mx.ipn.mcpserver.service.HistorialService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/historial")
@RequiredArgsConstructor
public class HistorialController {

    private final HistorialService historialService;

    @GetMapping("/{estudianteId}")
    public ResponseEntity<HistorialDTO> consultarHistorial(
            @PathVariable("estudianteId") Integer estudianteId){
        return ok(historialService.findByEstudianteId(estudianteId));
    }
}
