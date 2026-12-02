package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Materia impartida en un grupo.")
public class MateriaGrupoDTO {

    @Schema(description = "ID de la oferta de la materia en el grupo")
    private Integer grupoMateriaId;
    @Schema(description = "Clave de la materia")
    private String clave;
    @Schema(description = "Nombre de la materia")
    private String nombre;
    @Schema(description = "Créditos")
    private int creditos;
    @Schema(description = "Número de empleado del profesor", example = "EMP001")
    private String numeroEmpleadoProfesor;
    @Schema(description = "Nombre del profesor")
    private String profesor;
    @Schema(description = "Lugares disponibles en el grupo", example = "40")
    private int cupo;
}
