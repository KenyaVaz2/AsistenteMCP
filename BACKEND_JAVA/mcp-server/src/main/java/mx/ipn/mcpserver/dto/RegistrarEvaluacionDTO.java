package mx.ipn.mcpserver.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegistrarEvaluacionDTO {

    private static final String IDS = "Los IDs y el intento deben ser enteros positivos.";
    private static final String FINAL = "La calificación final debe estar entre 0 y 10.";
    private static final String SIN_COMPONENTES = "Debe proporcionar al menos un componente de evaluación.";

    @NotNull(message = IDS)
    @Positive(message = IDS)
    private Integer estudianteId;

    @NotNull(message = IDS)
    @Positive(message = IDS)
    private Integer grupoMateriaId;

    @NotNull(message = IDS)
    @Positive(message = IDS)
    private Integer materiaId;

    @NotNull(message = IDS)
    @Positive(message = IDS)
    private Integer grupoId;

    @NotNull(message = IDS)
    @Positive(message = IDS)
    private Integer profesorId;

    @NotNull(message = "El periodo debe tener formato YYYY-1 o YYYY-2.")
    @Pattern(regexp = "\\s*[0-9]{4}-[12]\\s*", message = "El periodo debe tener formato YYYY-1 o YYYY-2.")
    private String periodo;

    @NotNull(message = IDS)
    @Positive(message = IDS)
    private Integer intento;

    @NotEmpty(message = SIN_COMPONENTES)
    private List<@NotNull(message = ComponenteEvaluacionDTO.COMPONENTE_INVALIDO) @Valid ComponenteEvaluacionDTO> evaluaciones;

    @DecimalMin(value = "0", message = FINAL)
    @DecimalMax(value = "10", message = FINAL)
    private Double calificacionFinal;
}
