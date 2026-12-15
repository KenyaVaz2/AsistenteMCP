package mx.ipn.agent.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.ipn.agent.dto.OllamaEstadoResponse;
import mx.ipn.agent.dto.OllamaUrlRequest;
import mx.ipn.agent.exception.IntegracionException;
import mx.ipn.agent.service.OllamaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Permite que el notebook de Colab registre la URL de su tunel al arrancar (la URL cambia en cada
 * sesion). Requiere el mismo token Bearer que el resto del agent.
 */
@RestController
@RequestMapping("/admin/ollama")
@RequiredArgsConstructor
public class OllamaAdminController {

    private final OllamaService ollamaService;

    @GetMapping
    public OllamaEstadoResponse estado() {
        return new OllamaEstadoResponse(ollamaService.getBaseUrl(), ollamaService.getModelo());
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> cambiar(@Valid @RequestBody OllamaUrlRequest request) {
        String url;
        try {
            url = OllamaService.validarUrlDeTunel(request.getUrl());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
        try {
            ollamaService.verificar(url);
        } catch (IntegracionException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Ollama no respondio en esa URL.");
        }
        ollamaService.cambiarUrl(url);
        return ResponseEntity.noContent().build();
    }
}
