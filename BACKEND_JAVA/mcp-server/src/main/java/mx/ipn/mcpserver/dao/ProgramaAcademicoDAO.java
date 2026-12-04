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
    @Query("select p from ProgramaAcademico p where sin_mayusculas(p.clave) = sin_mayusculas(:clave)")
    Optional<ProgramaAcademico> findByClave(@Param("clave") String clave);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProgramaAcademico p where sin_mayusculas(p.clave) = sin_mayusculas(:clave)")
    Optional<ProgramaAcademico> findParaModificar(@Param("clave") String clave);

    //El nombre se busca sin distinguir mayusculas ni acentos
    @Query("select p from ProgramaAcademico p where sin_acentos(p.nombre) = sin_acentos(:nombre)")
    List<ProgramaAcademico> findByNombre(@Param("nombre") String nombre);
}
