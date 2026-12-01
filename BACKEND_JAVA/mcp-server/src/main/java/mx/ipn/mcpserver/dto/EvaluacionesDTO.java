package mx.ipn.mcpserver.dto;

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
public class EvaluacionesDTO {

    private Integer estudianteId;
    private Integer grupoMateriaId;
    private Integer materiaId;
    private Integer grupoId;
    private Integer profesorId;
    private String periodo;
    private Integer intento;
    private List<EvaluacionDTO> evaluaciones;
    private Double calificacionFinal;
    private Instant fechaCreacion;
    private Instant fechaActualizacion;

    @JsonAnyGetter
    private Map<String, Object> camposAdicionales;
}
