package mx.ipn.mcpserver.controller;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.MateriaDTO;
import mx.ipn.mcpserver.service.MateriaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/materias")
@RequiredArgsConstructor
public class MateriaController {

    private final MateriaService materiaService;

    @GetMapping("/{clave}")
    public ResponseEntity<MateriaDTO> consultarMateria(
            @PathVariable("clave") String clave){
        return ok(materiaService.findByClave(clave));
    }
}
