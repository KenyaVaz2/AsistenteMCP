package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Historial académico de un estudiante.")
public class HistorialDTO {

    @Schema(description = "ID interno del estudiante", example = "3")
    private Integer estudianteId;
    @Schema(description = "Periodos cursados")
    private List<PeriodoHistorialDTO> periodos;
}
