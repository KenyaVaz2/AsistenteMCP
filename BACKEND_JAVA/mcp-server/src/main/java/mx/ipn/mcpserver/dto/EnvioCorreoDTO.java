package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Resultado del envío de un expediente por correo.")
public class EnvioCorreoDTO {

    @Schema(description = "Boleta del estudiante", example = "2025000003")
    private String boleta;
    @Schema(description = "Correo al que se envió", example = "estudiante@correo.com")
    private String destinatario;
    @Schema(description = "Asunto del mensaje", example = "Tu expediente académico — AsistenteMCP")
    private String asunto;
    @Schema(description = "Nombre del PDF adjunto", example = "expediente_2025000003.pdf")
    private String archivo;
    @Schema(description = "Confirmación", example = "El expediente se envió a estudiante@correo.com")
    private String mensaje;
}
