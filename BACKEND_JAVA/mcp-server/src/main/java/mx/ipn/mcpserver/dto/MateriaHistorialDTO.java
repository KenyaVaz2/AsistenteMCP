package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Materia cursada en un periodo.")
public class MateriaHistorialDTO {

    @Schema(description = "ID de la oferta de la materia en el grupo")
    private Integer grupoMateriaId;
    @Schema(description = "ID de la materia")
    private Integer materiaId;
    @Schema(description = "ID del grupo")
    private Integer grupoId;
    @Schema(description = "ID del profesor")
    private Integer profesorId;
    @Schema(description = "Calificación obtenida")
    private Double calificacion;
    @Schema(description = "Estado de la materia")
    private String estado;
    @Schema(description = "Tipo de curso")
    private String tipoCurso;
    @Schema(description = "Número de intento")
    private Integer intento;
    @Schema(description = "Fecha de cierre (ISO 8601)")
    private Instant fechaCierre;
    @Schema(description = "Observaciones")
    private String observaciones;
}
