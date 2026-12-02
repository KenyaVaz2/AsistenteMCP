package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Grupo en un periodo, con las materias que se imparten.")
public class GrupoDTO {

    @Schema(description = "ID interno")
    private Integer id;
    @Schema(description = "Clave del grupo", example = "3CM1")
    private String claveGrupo;
    @Schema(description = "Periodo", example = "2026-2")
    private String periodo;
    @Schema(description = "Semestre del grupo", example = "3")
    private int semestre;
    @Schema(description = "Materias del grupo, con su profesor y cupo")
    private List<MateriaGrupoDTO> materias;
}
