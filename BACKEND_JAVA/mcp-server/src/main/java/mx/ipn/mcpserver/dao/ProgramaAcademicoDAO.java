package mx.ipn.mcpserver.dao;

import mx.ipn.mcpserver.entity.ProgramaAcademico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProgramaAcademicoDAO extends JpaRepository<ProgramaAcademico, Integer> {
    Optional<ProgramaAcademico> findByClave(String clave);
    List<ProgramaAcademico> findByNombre(String nombre);
}