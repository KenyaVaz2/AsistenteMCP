package mx.ipn.mcpserver.dao;

import jakarta.persistence.LockModeType;
import mx.ipn.mcpserver.entity.Grupo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface GrupoDAO extends JpaRepository<Grupo, Integer> {
    //(clave_grupo, periodo) es unico
    @Query("select g from Grupo g where sin_mayusculas(g.claveGrupo) = sin_mayusculas(:claveGrupo) and sin_mayusculas(g.periodo) = sin_mayusculas(:periodo)")
    Optional<Grupo> findByClaveGrupoAndPeriodo(@Param("claveGrupo") String claveGrupo,
                                               @Param("periodo") String periodo);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from Grupo g where sin_mayusculas(g.claveGrupo) = sin_mayusculas(:claveGrupo) and sin_mayusculas(g.periodo) = sin_mayusculas(:periodo)")
    Optional<Grupo> findParaModificar(@Param("claveGrupo") String claveGrupo, @Param("periodo") String periodo);
}
