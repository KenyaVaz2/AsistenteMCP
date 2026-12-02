package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Horario de un estudiante en un periodo.")
public class HorarioEstudianteDTO {

    @Schema(description = "ID interno del estudiante")
    private Integer id;
    @Schema(description = "Boleta del estudiante", example = "2025000003")
    private String boleta;
    @Schema(description = "Nombre del estudiante")
    private String nombre;
    @Schema(description = "Periodo", example = "2026-2")
    private String periodo;
    @Schema(description = "Bloques de horario de las inscripciones activas")
    private List<BloqueHorarioDTO> horario;
}
