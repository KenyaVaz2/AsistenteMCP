package mx.ipn.mcpserver.dao;

import mx.ipn.mcpserver.dto.MateriaCargaAcademicaDTO;
import mx.ipn.mcpserver.entity.EstadoInscripcion;
import mx.ipn.mcpserver.entity.Inscripcion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface InscripcionDAO extends JpaRepository<Inscripcion, Integer> {

    boolean existsByEstudianteId(Integer estudianteId);

    //Periodos en los que el estudiante tiene inscripciones con el estado indicado
    @Query("""
            select distinct g.periodo
            from Inscripcion i
            join GrupoMateria gm on i.grupoMateriaId = gm.id
            join Grupo g on gm.grupoId = g.id
            where i.estudianteId = :estudianteId
              and i.estado = :estado
            order by g.periodo
            """)
    List<String> findPeriodosByEstudianteIdAndEstado(@Param("estudianteId") Integer estudianteId,
                                                     @Param("estado") EstadoInscripcion estado);

    //Una sola consulta con joins para evitar N+1
    @Query("""
            select new mx.ipn.mcpserver.dto.MateriaCargaAcademicaDTO(
                gm.id, m.id, m.clave, m.nombre, m.creditos,
                g.claveGrupo, p.numeroEmpleado, p.nombre, gm.cupo)
            from Inscripcion i
            join GrupoMateria gm on i.grupoMateriaId = gm.id
            join Grupo g on gm.grupoId = g.id
            join Materia m on gm.materiaId = m.id
            join Profesor p on gm.profesorId = p.id
            where i.estudianteId = :estudianteId
              and i.estado = :estado
              and g.periodo = :periodo
            order by m.clave, gm.id
            """)
    List<MateriaCargaAcademicaDTO> findCargaAcademica(@Param("estudianteId") Integer estudianteId,
                                                      @Param("periodo") String periodo,
                                                      @Param("estado") EstadoInscripcion estado);
}
