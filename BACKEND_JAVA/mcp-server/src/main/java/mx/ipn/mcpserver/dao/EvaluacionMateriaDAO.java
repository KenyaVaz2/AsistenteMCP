package mx.ipn.mcpserver.dao;

import mx.ipn.mcpserver.document.EvaluacionMateria;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface EvaluacionMateriaDAO extends MongoRepository<EvaluacionMateria, String> {
    List<EvaluacionMateria> findByEstudianteIdAndPeriodo(Integer estudianteId, String periodo, Sort orden);
}
