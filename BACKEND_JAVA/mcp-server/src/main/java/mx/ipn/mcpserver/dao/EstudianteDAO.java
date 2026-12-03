package mx.ipn.mcpserver.dao;

import jakarta.persistence.LockModeType;
import mx.ipn.mcpserver.dto.EstudianteDTO;
import mx.ipn.mcpserver.entity.Estudiante;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EstudianteDAO extends JpaRepository<Estudiante, Integer> {
    //JPA ya vienen por default los metodos crud.

    Optional<Estudiante> findByBoleta(String boleta); //Consultar estudiante por no. de boleta

    @Query(value = """
            select new mx.ipn.mcpserver.dto.EstudianteDTO(
                e.id, e.nombre, e.boleta, e.correo, e.telefono, p.nombre)
            from Estudiante e join ProgramaAcademico p on p.id = e.programaAcademicoId
            """, countQuery = "select count(e) from Estudiante e")
    Page<EstudianteDTO> listar(Pageable pageable);

    //Bloquea la fila (SELECT ... FOR UPDATE) mientras se actualiza o elimina
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Estudiante e where e.boleta = :boleta")
    Optional<Estudiante> findByBoletaParaModificar(@Param("boleta") String boleta);

    boolean  existsByBoleta(String boleta);
    boolean existsByTelefono(String telefono);

    //Telefono usado por un estudiante distinto al indicado
    boolean existsByTelefonoAndIdNot(String telefono, Integer id);

}
