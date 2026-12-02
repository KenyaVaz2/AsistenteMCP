package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Evaluaciones de una materia e intento. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Evaluaciones de un estudiante en una materia, periodo e intento.")
public class EvaluacionesDTO {

    @Schema(description = "ID interno del estudiante", example = "3")
    private Integer estudianteId;
    @Schema(description = "ID de la oferta de la materia en el grupo")
    private Integer grupoMateriaId;
    @Schema(description = "ID de la materia")
    private Integer materiaId;
    @Schema(description = "ID del grupo")
    private Integer grupoId;
    @Schema(description = "ID del profesor")
    private Integer profesorId;
    @Schema(description = "Periodo", example = "2026-2")
    private String periodo;
    @Schema(description = "Número de intento", example = "1")
    private Integer intento;
    @Schema(description = "Componentes de evaluación")
    private List<EvaluacionDTO> evaluaciones;
    @Schema(description = "Calificación final (0 a 10)")
    private Double calificacionFinal;
    @Schema(description = "Fecha de creación (ISO 8601)")
    private Instant fechaCreacion;
    @Schema(description = "Fecha de actualización (ISO 8601)")
    private Instant fechaActualizacion;

    @JsonAnyGetter
    private Map<String, Object> camposAdicionales;
}
