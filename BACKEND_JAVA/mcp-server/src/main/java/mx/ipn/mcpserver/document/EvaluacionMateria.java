package mx.ipn.mcpserver.document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Documento de la coleccion evaluaciones: estudiante + materia + periodo + intento. */
@Getter
@Setter
@NoArgsConstructor
@Document(collection = "evaluaciones")
public class EvaluacionMateria {

    @Id
    private String id;

    @Field("estudiante_id")
    private Integer estudianteId;

    @Field("grupo_materia_id")
    private Integer grupoMateriaId;

    @Field("materia_id")
    private Integer materiaId;

    @Field("grupo_id")
    private Integer grupoId;

    @Field("profesor_id")
    private Integer profesorId;

    private String periodo;
    private Integer intento;

    private List<Evaluacion> evaluaciones = new ArrayList<>();

    @Field("calificacion_final")
    private Double calificacionFinal;

    @Field("fecha_creacion")
    private Instant fechaCreacion;

    @Field("fecha_actualizacion")
    private Instant fechaActualizacion;

    //Campos no modelados; se llenan al leer (ver config.MongoConfig)
    @Transient
    private Map<String, Object> camposAdicionales = new LinkedHashMap<>();
}
