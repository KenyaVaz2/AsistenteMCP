package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos para registrar las evaluaciones de un estudiante en una materia.")
public class RegistrarEvaluacionDTO {

    private static final String IDS = "Los IDs y el intento deben ser enteros positivos.";
    private static final String FINAL = "La calificación final debe estar entre 0 y 10.";
    private static final String SIN_COMPONENTES = "Debe proporcionar al menos un componente de evaluación.";

    @NotNull(message = IDS)
    @Positive(message = IDS)
    @Schema(description = "ID interno del estudiante", example = "3")
    private Integer estudianteId;

    @NotNull(message = IDS)
    @Positive(message = IDS)
    @Schema(description = "ID de la oferta de la materia en el grupo")
    private Integer grupoMateriaId;

    @NotNull(message = IDS)
    @Positive(message = IDS)
    @Schema(description = "ID de la materia")
    private Integer materiaId;

    @NotNull(message = IDS)
    @Positive(message = IDS)
    @Schema(description = "ID del grupo")
    private Integer grupoId;

    @NotNull(message = IDS)
    @Positive(message = IDS)
    @Schema(description = "ID del profesor")
    private Integer profesorId;

    @NotNull(message = "El periodo debe tener formato YYYY-1 o YYYY-2.")
    @Pattern(regexp = "\\s*[0-9]{4}-[12]\\s*", message = "El periodo debe tener formato YYYY-1 o YYYY-2.")
    @Schema(description = "Periodo con formato YYYY-1 o YYYY-2", example = "2026-2")
    private String periodo;

    @NotNull(message = IDS)
    @Positive(message = IDS)
    @Schema(description = "Número de intento (entero positivo)", example = "1")
    private Integer intento;

    @NotEmpty(message = SIN_COMPONENTES)
    @Schema(description = "Componentes de evaluación; debe haber al menos uno")
    private List<@NotNull(message = ComponenteEvaluacionDTO.COMPONENTE_INVALIDO) @Valid ComponenteEvaluacionDTO> evaluaciones;

    @DecimalMin(value = "0", message = FINAL)
    @DecimalMax(value = "10", message = FINAL)
    @Schema(description = "Calificación final entre 0 y 10 (opcional)")
    private Double calificacionFinal;
}
