package mx.ipn.mcpserver.dao;

import mx.ipn.mcpserver.dto.BloqueHorarioDTO;
import mx.ipn.mcpserver.entity.EstadoInscripcion;
import mx.ipn.mcpserver.entity.Horario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface HorarioDAO extends JpaRepository<Horario, Integer> {

    //h.dia es el tipo ENUM dia_semana, por lo que el orden es LUNES..VIERNES
    @Query("""
            select new mx.ipn.mcpserver.dto.BloqueHorarioDTO(
                gm.id, m.clave, m.nombre, g.claveGrupo, p.numeroEmpleado, p.nombre,
                h.dia, h.horaInicio, h.horaFin, s.numero, s.tipo)
            from Inscripcion i
            join GrupoMateria gm on i.grupoMateriaId = gm.id
            join Grupo g on gm.grupoId = g.id
            join Materia m on gm.materiaId = m.id
            join Profesor p on gm.profesorId = p.id
            join Horario h on h.grupoMateriaId = gm.id
            join Salon s on h.salonId = s.id
            where i.estudianteId = :estudianteId
              and i.estado = :estado
              and g.periodo = :periodo
            order by h.dia, h.horaInicio, h.id
            """)
    List<BloqueHorarioDTO> findBloquesByEstudiante(@Param("estudianteId") Integer estudianteId,
                                                   @Param("periodo") String periodo,
                                                   @Param("estado") EstadoInscripcion estado);
}
