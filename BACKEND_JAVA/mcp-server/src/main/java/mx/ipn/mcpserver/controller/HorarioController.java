package mx.ipn.mcpserver.controller;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.HorarioEstudianteDTO;
import mx.ipn.mcpserver.service.HorarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/horarios")
@RequiredArgsConstructor
public class HorarioController {

    private final HorarioService horarioService;

    //GET /horarios/2025000003?periodo=2026-2
    @GetMapping("/{boleta}")
    public ResponseEntity<HorarioEstudianteDTO> consultarHorario(
            @PathVariable("boleta") String boleta,
            @RequestParam("periodo") String periodo){
        return ok(horarioService.findByBoletaAndPeriodo(boleta, periodo));
    }
}
