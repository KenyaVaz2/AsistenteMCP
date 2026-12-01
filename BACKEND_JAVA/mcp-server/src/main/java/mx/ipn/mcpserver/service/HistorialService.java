package mx.ipn.mcpserver.service;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dao.HistorialAcademicoDAO;
import mx.ipn.mcpserver.document.HistorialAcademico;
import mx.ipn.mcpserver.document.MateriaCursada;
import mx.ipn.mcpserver.document.PeriodoAcademico;
import mx.ipn.mcpserver.dto.HistorialDTO;
import mx.ipn.mcpserver.dto.MateriaHistorialDTO;
import mx.ipn.mcpserver.dto.PeriodoHistorialDTO;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class HistorialService {

    private final HistorialAcademicoDAO historialDAO;

    public HistorialDTO findByEstudianteId(Integer estudianteId) {
        return buscarPorEstudianteId(estudianteId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe historial académico para el estudiante con ID " + estudianteId));
    }

    public Optional<HistorialDTO> buscarPorEstudianteId(Integer estudianteId) {
        return historialDAO.findByEstudianteId(estudianteId).map(this::convertirADTO);
    }

    private HistorialDTO convertirADTO(HistorialAcademico historial) {
        return new HistorialDTO(
                historial.getEstudianteId(),
                historial.getPeriodos().stream().map(this::convertirADTO).toList());
    }

    private PeriodoHistorialDTO convertirADTO(PeriodoAcademico periodo) {
        return new PeriodoHistorialDTO(
                periodo.getPeriodo(),
                periodo.getSemestre(),
                periodo.getMaterias().stream().map(this::convertirADTO).toList());
    }

    private MateriaHistorialDTO convertirADTO(MateriaCursada materia) {
        return new MateriaHistorialDTO(
                materia.getGrupoMateriaId(),
                materia.getMateriaId(),
                materia.getGrupoId(),
                materia.getProfesorId(),
                materia.getCalificacion(),
                materia.getEstado(),
                materia.getTipoCurso(),
                materia.getIntento(),
                materia.getFechaCierre(),
                materia.getObservaciones());
    }
}
