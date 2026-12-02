package mx.ipn.mcpserver.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dto.EnvioCorreoDTO;
import mx.ipn.mcpserver.service.CorreoService;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static org.springframework.http.ResponseEntity.ok;

@RestController
@RequestMapping("/estudiantes/{boleta}")
@RequiredArgsConstructor
@Tag(name = "Correo", description = "Envío del expediente académico por correo.")
public class CorreoController {

    private final CorreoService correoService;

    @Operation(summary = "Envío del expediente académico",
            description = "Genera el expediente en PDF y lo envía como adjunto al correo registrado del "
                    + "estudiante. No guarda el archivo. Cada llamada envía un correo real.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "El servidor de correo aceptó el mensaje",
                    content = @Content(schema = @Schema(implementation = EnvioCorreoDTO.class))),
            @ApiResponse(responseCode = "400", description = "El correo del estudiante no es válido o es de un dominio de ejemplo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "No existe un estudiante con esa boleta",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "500", description = "No fue posible generar el PDF",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "502", description = "Falló la autenticación o el envío por SMTP",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "503", description = "Faltan las credenciales de correo",
                    content = @Content(mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)))
    })
    @PostMapping("/enviarExpediente")
    public ResponseEntity<EnvioCorreoDTO> enviarExpediente(
            @Parameter(description = "Boleta del estudiante", example = "2025000003")
            @PathVariable("boleta") String boleta) {
        return ok(correoService.enviarExpediente(boleta));
    }
}
