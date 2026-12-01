package mx.ipn.mcpserver.controller;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.ExpedienteDTO;
import mx.ipn.mcpserver.service.ExpedienteService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/expedientes")
@RequiredArgsConstructor
public class ExpedienteController {

    private final ExpedienteService expedienteService;

    @GetMapping("/{boleta}")
    public ResponseEntity<ExpedienteDTO> consultarExpediente(
            @PathVariable("boleta") String boleta){
        return ok(expedienteService.findByBoleta(boleta));
    }
}
