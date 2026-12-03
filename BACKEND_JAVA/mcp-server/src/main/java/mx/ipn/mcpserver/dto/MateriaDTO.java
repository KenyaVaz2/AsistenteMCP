package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos de una materia.")
public class MateriaDTO {

    @Schema(description = "ID interno")
    private Integer id;
    @Schema(description = "Clave de la materia", example = "ISC101")
    private String clave;
    @Schema(description = "Nombre de la materia")
    private String nombre;
    @Schema(description = "Créditos de la materia", example = "8")
    private int creditos;
    @Schema(description = "Semestre en que se cursa", example = "1")
    private int semestre;
    @Schema(description = "Nombre del programa académico al que pertenece")
    private String programaAcademico;
    @Schema(description = "ID del programa académico")
    private Integer programaAcademicoId;
}
