package mx.ipn.mcpserver.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Materia de la carga académica de un estudiante.")
public class MateriaCargaAcademicaDTO {

    @Schema(description = "ID de la oferta de la materia en el grupo")
    private Integer grupoMateriaId;
    @Schema(description = "ID de la materia")
    private Integer materiaId;
    @Schema(description = "Clave de la materia")
    private String claveMateria;
    @Schema(description = "Nombre de la materia")
    private String materia;
    @Schema(description = "Créditos")
    private int creditos;
    @Schema(description = "Clave del grupo")
    private String claveGrupo;
    @Schema(description = "Número de empleado del profesor")
    private String numeroEmpleadoProfesor;
    @Schema(description = "Nombre del profesor")
    private String profesor;
    @Schema(description = "Cupo del grupo")
    private int cupo;
    @Schema(description = "Número de intento")
    private Integer intento;
    @Schema(description = "Calificación final, si ya existe")
    private Double calificacionFinal;
    @Schema(description = "Evaluaciones de la materia")
    private List<EvaluacionDTO> evaluaciones = new ArrayList<>();

    //Datos que vienen de MySQL; las evaluaciones se agregan en el Service
    public MateriaCargaAcademicaDTO(Integer grupoMateriaId, Integer materiaId, String claveMateria,
                                    String materia, int creditos, String claveGrupo,
                                    String numeroEmpleadoProfesor, String profesor, int cupo) {
        this.grupoMateriaId = grupoMateriaId;
        this.materiaId = materiaId;
        this.claveMateria = claveMateria;
        this.materia = materia;
        this.creditos = creditos;
        this.claveGrupo = claveGrupo;
        this.numeroEmpleadoProfesor = numeroEmpleadoProfesor;
        this.profesor = profesor;
        this.cupo = cupo;
    }
}
