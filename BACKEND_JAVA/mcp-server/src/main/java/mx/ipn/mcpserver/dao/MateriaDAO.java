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
    @Query("select m from Materia m where sin_mayusculas(m.clave) = sin_mayusculas(:clave)")
    Optional<Materia> findByClave(@Param("clave") String clave);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Materia m where sin_mayusculas(m.clave) = sin_mayusculas(:clave)")
    Optional<Materia> findParaModificar(@Param("clave") String clave);

    @Query(value = """
            select new mx.ipn.mcpserver.dto.MateriaDTO(
                m.id, m.clave, m.nombre, m.creditos, m.semestre, p.nombre, p.id)
            from Materia m join ProgramaAcademico p on p.id = m.programaAcademicoId
            """, countQuery = "select count(m) from Materia m")
    Page<MateriaDTO> listar(Pageable pageable);
}
