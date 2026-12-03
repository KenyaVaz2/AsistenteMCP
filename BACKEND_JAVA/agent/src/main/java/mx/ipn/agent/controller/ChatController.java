package mx.ipn.agent.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.ipn.agent.dto.ChatRequest;
import mx.ipn.agent.dto.ChatResponse;
import mx.ipn.agent.service.ChatService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @GetMapping("/acceso")
    public ResponseEntity<Void> comprobarAcceso() {
        return ResponseEntity.noContent().build();
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ChatResponse> chat(
            @Valid
            @RequestBody
            ChatRequest request){
        return ok(chatService.chat(request));
    }
}
