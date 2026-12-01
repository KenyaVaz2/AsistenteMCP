package mx.ipn.mcpserver.document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Document(collection = "historial_academico")
public class HistorialAcademico {

    @Id
    private String id;

    @Field("estudiante_id")
    private Integer estudianteId;

    private List<PeriodoAcademico> periodos = new ArrayList<>();

    @Field("fecha_creacion")
    private Instant fechaCreacion;

    @Field("fecha_actualizacion")
    private Instant fechaActualizacion;
}
