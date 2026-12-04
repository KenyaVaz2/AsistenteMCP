package mx.ipn.mcpserver.dao;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import mx.ipn.mcpserver.entity.Profesor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProfesorDAO extends JpaRepository<Profesor, Integer> {
    @Query("select p from Profesor p where sin_mayusculas(p.numeroEmpleado) = sin_mayusculas(:numeroEmpleado)")
    Optional<Profesor> findByNumeroEmpleado(@Param("numeroEmpleado") String numeroEmpleado);
}
