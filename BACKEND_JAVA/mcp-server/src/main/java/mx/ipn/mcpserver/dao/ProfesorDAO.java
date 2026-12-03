package mx.ipn.mcpserver.dao;

import jakarta.persistence.LockModeType;
import mx.ipn.mcpserver.entity.Profesor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProfesorDAO extends JpaRepository<Profesor, Integer> {
    Optional<Profesor> findByNumeroEmpleado(String numeroEmpleado);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Profesor e where e.numeroEmpleado = :numeroEmpleado")
    Optional<Profesor> findParaModificar(@Param("numeroEmpleado") String numeroEmpleado);
}
