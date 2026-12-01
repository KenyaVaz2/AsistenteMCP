package mx.ipn.mcpserver.dao;

import mx.ipn.mcpserver.entity.Materia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MateriaDAO extends JpaRepository<Materia, Integer> {
    Optional<Materia> findByClave(String clave);
}
