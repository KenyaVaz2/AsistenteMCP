package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Componente de evaluación que se registra.")
public class ComponenteEvaluacionDTO {

    static final String COMPONENTE_INVALIDO = "Cada evaluación requiere tipo permitido, nombre, "
            + "calificación de 0 a 10, fecha válida y ponderación opcional de 0 a 100.";

    @NotBlank(message = COMPONENTE_INVALIDO)
    @Pattern(regexp = "\\s*(PARCIAL|PROYECTO|PRACTICA|LABORATORIO|EXPOSICION|TAREA|EXAMEN_FINAL|OTRO)\\s*",
            message = COMPONENTE_INVALIDO)
    @Schema(description = "Tipo de evaluación", example = "PARCIAL",
            allowableValues = {"PARCIAL", "PROYECTO", "PRACTICA", "LABORATORIO", "EXPOSICION", "TAREA", "EXAMEN_FINAL", "OTRO"})
    private String tipo;

    @NotBlank(message = COMPONENTE_INVALIDO)
    @Schema(description = "Nombre del componente")
    private String nombre;

    @NotNull(message = COMPONENTE_INVALIDO)
    @DecimalMin(value = "0", message = COMPONENTE_INVALIDO)
    @DecimalMax(value = "10", message = COMPONENTE_INVALIDO)
    @Schema(description = "Calificación obtenida")
    private Double calificacion;

    @NotNull(message = COMPONENTE_INVALIDO)
    @Schema(description = "Fecha y hora con zona horaria (ISO 8601)", example = "2026-09-17T18:30:00-06:00")
    private OffsetDateTime fecha; //ISO 8601 con zona horaria

    @DecimalMin(value = "0", message = COMPONENTE_INVALIDO)
    @DecimalMax(value = "100", message = COMPONENTE_INVALIDO)
    @Schema(description = "Ponderación del componente")
    private Double ponderacion;

    @Schema(description = "Observaciones")
    private String observaciones;

    @Schema(description = "Detalle libre del componente")
    private Map<String, Object> detalles;

    @Schema(description = "Entregables asociados")
    private List<@NotNull(message = EntregableDTO.ENTREGABLE_INVALIDO) @Valid EntregableDTO> entregables;
}
