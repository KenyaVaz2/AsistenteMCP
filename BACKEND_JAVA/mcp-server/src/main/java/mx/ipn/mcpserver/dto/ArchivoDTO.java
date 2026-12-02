package mx.ipn.mcpserver.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Metadatos de un archivo. Nunca incluye el contenido binario. */
@Data
@NoArgsConstructor
@AllArgsConstructor //el DAO lo usa para proyectar la consulta sin leer el contenido
@JsonPropertyOrder({"id", "nombre", "tipoMime", "tamano", "fechaSubida"})
@Schema(description = "Metadatos de un archivo de un estudiante.")
public class ArchivoDTO {

    @Schema(description = "ID del archivo", example = "1")
    private Integer id;
    @Schema(description = "Nombre original del archivo", example = "constancia.pdf")
    private String nombre;
    @Schema(description = "Tipo MIME", example = "application/pdf")
    private String tipoMime;
    @Schema(description = "Tamaño en bytes", example = "20480")
    private Long tamano;
    @Schema(description = "Fecha y hora en que se subió", example = "2026-12-02T10:15:30")
    private LocalDateTime fechaSubida;
}
