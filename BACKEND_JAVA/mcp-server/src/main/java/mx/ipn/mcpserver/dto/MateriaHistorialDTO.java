package mx.ipn.mcpserver.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MateriaHistorialDTO {

    private Integer grupoMateriaId;
    private Integer materiaId;
    private Integer grupoId;
    private Integer profesorId;
    private Double calificacion;
    private String estado;
    private String tipoCurso;
    private Integer intento;
    private Instant fechaCierre;
    private String observaciones;
}
