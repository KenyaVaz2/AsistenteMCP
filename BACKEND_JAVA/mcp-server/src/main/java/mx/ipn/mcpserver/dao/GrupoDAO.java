package mx.ipn.mcpserver.dao;

import mx.ipn.mcpserver.entity.Grupo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GrupoDAO extends JpaRepository<Grupo, Integer> {
    //(clave_grupo, periodo) es unico
    Optional<Grupo> findByClaveGrupoAndPeriodo(String claveGrupo, String periodo);
}
