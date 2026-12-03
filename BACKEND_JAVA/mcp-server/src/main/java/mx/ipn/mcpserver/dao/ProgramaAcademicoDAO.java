package mx.ipn.mcpserver.dao;

import jakarta.persistence.LockModeType;
import mx.ipn.mcpserver.entity.ProgramaAcademico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProgramaAcademicoDAO extends JpaRepository<ProgramaAcademico, Integer> {
    Optional<ProgramaAcademico> findByClave(String clave);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ProgramaAcademico e where e.clave = :clave")
    Optional<ProgramaAcademico> findParaModificar(@Param("clave") String clave);
    List<ProgramaAcademico> findByNombre(String nombre);
}
