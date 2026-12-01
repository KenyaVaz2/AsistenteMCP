package mx.ipn.mcpserver.dao;

import mx.ipn.mcpserver.document.HistorialAcademico;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface HistorialAcademicoDAO extends MongoRepository<HistorialAcademico, String> {
    //estudiante_id tiene indice unico
    Optional<HistorialAcademico> findByEstudianteId(Integer estudianteId);
}
