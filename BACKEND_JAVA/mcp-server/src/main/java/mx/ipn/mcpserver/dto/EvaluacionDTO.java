package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Componente de evaluación (examen, tarea, proyecto, etc.).")
public class EvaluacionDTO {

    @Schema(description = "Tipo de evaluación")
    private String tipo;
    @Schema(description = "Nombre del componente")
    private String nombre;
    @Schema(description = "Calificación obtenida")
    private Double calificacion;
    @Schema(description = "Ponderación del componente")
    private Double ponderacion;
    @Schema(description = "Fecha (ISO 8601)")
    private Instant fecha;
    @Schema(description = "Detalle libre del componente")
    private Object detalles;
    @Schema(description = "Entregables asociados")
    private Object entregables;
    @Schema(description = "Observaciones")
    private String observaciones;

    @JsonAnyGetter
    private Map<String, Object> camposAdicionales;
}
