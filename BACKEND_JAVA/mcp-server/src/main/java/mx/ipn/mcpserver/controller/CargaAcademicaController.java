package mx.ipn.mcpserver.controller;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.CargaAcademicaDTO;
import mx.ipn.mcpserver.service.CargaAcademicaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/cargaAcademica")
@RequiredArgsConstructor
public class CargaAcademicaController {

    private final CargaAcademicaService cargaAcademicaService;

    //GET /cargaAcademica/2025000003?periodo=2026-2
    @GetMapping("/{boleta}")
    public ResponseEntity<CargaAcademicaDTO> consultarCargaAcademica(
            @PathVariable("boleta") String boleta,
            @RequestParam("periodo") String periodo){
        return ok(cargaAcademicaService.findByBoletaAndPeriodo(boleta, periodo));
    }
}
