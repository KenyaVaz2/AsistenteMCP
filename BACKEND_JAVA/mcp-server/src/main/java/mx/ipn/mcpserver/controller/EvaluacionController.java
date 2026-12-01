package mx.ipn.mcpserver.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.EvaluacionesDTO;
import mx.ipn.mcpserver.dto.RegistrarEvaluacionDTO;
import mx.ipn.mcpserver.service.EvaluacionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/evaluaciones")
@RequiredArgsConstructor
public class EvaluacionController {

    private final EvaluacionService evaluacionService;

    //GET /evaluaciones/3?periodo=2026-2
    @GetMapping("/{estudianteId}")
    public ResponseEntity<List<EvaluacionesDTO>> consultarEvaluaciones(
            @PathVariable("estudianteId") Integer estudianteId,
            @RequestParam("periodo") String periodo){
        return ok(evaluacionService.findByEstudianteIdAndPeriodo(estudianteId, periodo));
    }

    @PostMapping("/registrarEvaluacion")
    public ResponseEntity<EvaluacionesDTO> registrarEvaluacion(
            @Valid
            @RequestBody
            RegistrarEvaluacionDTO dto){
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(evaluacionService.registrarEvaluacion(dto));
    }
}
