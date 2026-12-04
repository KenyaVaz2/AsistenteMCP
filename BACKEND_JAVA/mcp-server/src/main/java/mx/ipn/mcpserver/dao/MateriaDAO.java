package mx.ipn.mcpserver.dao;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import mx.ipn.mcpserver.entity.Materia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MateriaDAO extends JpaRepository<Materia, Integer> {
    @Query("select m from Materia m where sin_mayusculas(m.clave) = sin_mayusculas(:clave)")
    Optional<Materia> findByClave(@Param("clave") String clave);
}
