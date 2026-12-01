package mx.ipn.mcpserver.dao;

import mx.ipn.mcpserver.entity.Profesor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProfesorDAO extends JpaRepository<Profesor, Integer> {
    Optional<Profesor> findByNumeroEmpleado(String numeroEmpleado);
}
