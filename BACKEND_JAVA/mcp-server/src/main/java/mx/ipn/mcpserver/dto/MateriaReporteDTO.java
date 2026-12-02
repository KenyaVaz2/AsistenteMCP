package mx.ipn.mcpserver.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Materia del historial con los nombres ya resueltos. Solo se usa para generar el PDF. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MateriaReporteDTO {

    private String periodo;
    private Integer semestre;
    private Integer materiaId;
    private String claveMateria;
    private String materia;
    private Integer creditos; //null si la materia no se encontro en el catalogo
    private String claveGrupo;
    private String profesor;
    private Double calificacion;
    private String estado;
    private String tipoCurso;
    private Integer intento;
}
