package mx.ipn.mcpserver.dto;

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
public class EvaluacionDTO {

    private String tipo;
    private String nombre;
    private Double calificacion;
    private Double ponderacion;
    private Instant fecha;
    private Object detalles;
    private Object entregables;
    private String observaciones;

    @JsonAnyGetter
    private Map<String, Object> camposAdicionales;
}
