package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Periodo del historial académico.")
public class PeriodoHistorialDTO {

    @Schema(description = "Periodo", example = "2026-2")
    private String periodo;
    @Schema(description = "Semestre cursado")
    private Integer semestre;
    @Schema(description = "Materias del periodo")
    private List<MateriaHistorialDTO> materias;
}
