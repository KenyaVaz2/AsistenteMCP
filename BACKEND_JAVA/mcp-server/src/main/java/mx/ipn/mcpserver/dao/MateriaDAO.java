package mx.ipn.mcpserver.dao;

import jakarta.persistence.LockModeType;
import mx.ipn.mcpserver.dto.MateriaDTO;
import mx.ipn.mcpserver.entity.Materia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MateriaDAO extends JpaRepository<Materia, Integer> {
    Optional<Materia> findByClave(String clave);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Materia e where e.clave = :clave")
    Optional<Materia> findParaModificar(@Param("clave") String clave);

    @Query(value = """
            select new mx.ipn.mcpserver.dto.MateriaDTO(
                m.id, m.clave, m.nombre, m.creditos, m.semestre, p.nombre, p.id)
            from Materia m join ProgramaAcademico p on p.id = m.programaAcademicoId
            """, countQuery = "select count(m) from Materia m")
    Page<MateriaDTO> listar(Pageable pageable);
}
