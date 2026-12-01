package mx.ipn.mcpserver.dto;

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
public class ComponenteEvaluacionDTO {

    static final String COMPONENTE_INVALIDO = "Cada evaluación requiere tipo permitido, nombre, "
            + "calificación de 0 a 10, fecha válida y ponderación opcional de 0 a 100.";

    @NotBlank(message = COMPONENTE_INVALIDO)
    @Pattern(regexp = "\\s*(PARCIAL|PROYECTO|PRACTICA|LABORATORIO|EXPOSICION|TAREA|EXAMEN_FINAL|OTRO)\\s*",
            message = COMPONENTE_INVALIDO)
    private String tipo;

    @NotBlank(message = COMPONENTE_INVALIDO)
    private String nombre;

    @NotNull(message = COMPONENTE_INVALIDO)
    @DecimalMin(value = "0", message = COMPONENTE_INVALIDO)
    @DecimalMax(value = "10", message = COMPONENTE_INVALIDO)
    private Double calificacion;

    @NotNull(message = COMPONENTE_INVALIDO)
    private OffsetDateTime fecha; //ISO 8601 con zona horaria

    @DecimalMin(value = "0", message = COMPONENTE_INVALIDO)
    @DecimalMax(value = "100", message = COMPONENTE_INVALIDO)
    private Double ponderacion;

    private String observaciones;

    private Map<String, Object> detalles;

    private List<@NotNull(message = EntregableDTO.ENTREGABLE_INVALIDO) @Valid EntregableDTO> entregables;
}
