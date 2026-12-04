package mx.ipn.mcpserver.dao;

import mx.ipn.mcpserver.dto.MateriaGrupoDTO;
import mx.ipn.mcpserver.entity.GrupoMateria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface GrupoMateriaDAO extends JpaRepository<GrupoMateria, Integer> {

    @Query("""
            select new mx.ipn.mcpserver.dto.MateriaGrupoDTO(
                gm.id, m.clave, m.nombre, m.creditos, p.numeroEmpleado, p.nombre, gm.cupo)
            from GrupoMateria gm
            join Materia m on gm.materiaId = m.id
            join Profesor p on gm.profesorId = p.id
            where gm.grupoId = :grupoId
            order by gm.materiaId
            """)
    List<MateriaGrupoDTO> findMateriasByGrupoId(@Param("grupoId") Integer grupoId);
}
