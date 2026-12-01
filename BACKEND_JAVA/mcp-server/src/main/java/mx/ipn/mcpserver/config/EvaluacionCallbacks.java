package mx.ipn.mcpserver.config;

import mx.ipn.mcpserver.document.Evaluacion;
import mx.ipn.mcpserver.document.EvaluacionMateria;
import org.bson.Document;
import org.springframework.data.mongodb.core.mapping.event.AfterConvertCallback;
import org.springframework.data.mongodb.core.mapping.event.BeforeSaveCallback;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Ajustes para la estructura libre de los documentos de evaluaciones. */
@Component
public class EvaluacionCallbacks
        implements AfterConvertCallback<EvaluacionMateria>, BeforeSaveCallback<EvaluacionMateria> {

    private static final Set<String> CAMPOS_DOCUMENTO = Set.of("_id", "estudiante_id", "grupo_materia_id",
            "materia_id", "grupo_id", "profesor_id", "periodo", "intento", "evaluaciones",
            "calificacion_final", "fecha_creacion", "fecha_actualizacion");

    private static final Set<String> CAMPOS_EVALUACION = Set.of("tipo", "nombre", "calificacion",
            "ponderacion", "fecha", "observaciones", "detalles", "entregables");

    /** Conserva al leer los campos que no estan modelados. */
    @Override
    public EvaluacionMateria onAfterConvert(EvaluacionMateria entidad, Document origen, String coleccion) {
        entidad.setCamposAdicionales(extras(origen, CAMPOS_DOCUMENTO));

        List<Document> componentes = origen.getList("evaluaciones", Document.class, List.of());
        List<Evaluacion> evaluaciones = entidad.getEvaluaciones();
        for (int i = 0; i < componentes.size() && i < evaluaciones.size(); i++) {
            evaluaciones.get(i).setCamposAdicionales(extras(componentes.get(i), CAMPOS_EVALUACION));
        }
        return entidad;
    }

    /**
     * Spring Data omite los valores null dentro de los mapas. detalles y
     * entregables se guardan tal como los envio el usuario.
     */
    @Override
    public EvaluacionMateria onBeforeSave(EvaluacionMateria entidad, Document destino, String coleccion) {
        List<Document> componentes = destino.getList("evaluaciones", Document.class, List.of());
        List<Evaluacion> evaluaciones = entidad.getEvaluaciones();
        for (int i = 0; i < componentes.size() && i < evaluaciones.size(); i++) {
            Evaluacion evaluacion = evaluaciones.get(i);
            if (evaluacion.getDetalles() != null) {
                componentes.get(i).put("detalles", evaluacion.getDetalles());
            }
            if (evaluacion.getEntregables() != null) {
                componentes.get(i).put("entregables", evaluacion.getEntregables());
            }
        }
        return entidad;
    }

    private Map<String, Object> extras(Document documento, Set<String> conocidos) {
        Map<String, Object> extras = new LinkedHashMap<>(documento);
        extras.keySet().removeAll(conocidos);
        return extras;
    }
}
