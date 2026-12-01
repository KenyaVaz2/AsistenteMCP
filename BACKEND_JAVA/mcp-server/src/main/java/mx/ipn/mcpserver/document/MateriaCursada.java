package mx.ipn.mcpserver.document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
public class MateriaCursada {

    @Field("grupo_materia_id")
    private Integer grupoMateriaId;

    @Field("materia_id")
    private Integer materiaId;

    @Field("grupo_id")
    private Integer grupoId;

    @Field("profesor_id")
    private Integer profesorId;

    private Double calificacion;
    private String estado;

    @Field("tipo_curso")
    private String tipoCurso;

    private Integer intento;

    @Field("fecha_cierre")
    private Instant fechaCierre;

    private String observaciones;
}
