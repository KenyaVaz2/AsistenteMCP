package mx.ipn.mcpserver.controller;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.GrupoDTO;
import mx.ipn.mcpserver.service.GrupoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/grupos")
@RequiredArgsConstructor
public class GrupoController {

    private final GrupoService grupoService;

    //GET /grupos/3CM1?periodo=2026-2
    @GetMapping("/{claveGrupo}")
    public ResponseEntity<GrupoDTO> consultarGrupo(
            @PathVariable("claveGrupo") String claveGrupo,
            @RequestParam("periodo") String periodo){
        return ok(grupoService.findByClaveGrupoAndPeriodo(claveGrupo, periodo));
    }
}
