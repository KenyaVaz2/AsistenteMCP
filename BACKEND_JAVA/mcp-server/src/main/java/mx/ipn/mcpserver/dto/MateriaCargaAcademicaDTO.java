package mx.ipn.mcpserver.dto;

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
public class MateriaCargaAcademicaDTO {

    private Integer grupoMateriaId;
    private Integer materiaId;
    private String claveMateria;
    private String materia;
    private int creditos;
    private String claveGrupo;
    private String numeroEmpleadoProfesor;
    private String profesor;
    private int cupo;
    private Integer intento;
    private Double calificacionFinal;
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
