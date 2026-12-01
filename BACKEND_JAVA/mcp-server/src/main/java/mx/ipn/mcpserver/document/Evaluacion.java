package mx.ipn.mcpserver.document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.bson.Document;
import org.springframework.data.annotation.Transient;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Componente evaluado (parcial, proyecto, practica...) dentro de EvaluacionMateria. */
@Getter
@Setter
@NoArgsConstructor
public class Evaluacion {

    private String tipo;
    private String nombre;
    private Double calificacion;
    private Double ponderacion;
    private Instant fecha;
    private String observaciones;
    private Document detalles;            //estructura libre
    private List<Document> entregables;   //nombre, tipo, referencia y campos libres

    @Transient
    private Map<String, Object> camposAdicionales = new LinkedHashMap<>();
}
