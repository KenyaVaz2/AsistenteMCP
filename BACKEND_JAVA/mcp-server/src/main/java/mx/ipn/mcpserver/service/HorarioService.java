package mx.ipn.mcpserver.service;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dao.EstudianteDAO;
import mx.ipn.mcpserver.dao.HorarioDAO;
import mx.ipn.mcpserver.dto.HorarioEstudianteDTO;
import mx.ipn.mcpserver.entity.EstadoInscripcion;
import mx.ipn.mcpserver.entity.Estudiante;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class HorarioService {

    private final EstudianteDAO estudianteDAO;
    private final HorarioDAO horarioDAO;

    //Solo considera inscripciones ACTIVAS del periodo
    @Transactional(readOnly = true)
    public HorarioEstudianteDTO findByBoletaAndPeriodo(String boleta, String periodo) {
        Estudiante estudiante = estudianteDAO.findByBoleta(boleta)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe un estudiante con la boleta " + boleta));

        return new HorarioEstudianteDTO(
                estudiante.getId(),
                estudiante.getBoleta(),
                estudiante.getNombre(),
                periodo,
                horarioDAO.findBloquesByEstudiante(estudiante.getId(), periodo, EstadoInscripcion.ACTIVA));
    }
}
