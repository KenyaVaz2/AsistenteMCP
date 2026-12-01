package mx.ipn.mcpserver.service;

import lombok.RequiredArgsConstructor;
import mx.ipn.mcpserver.dao.EstudianteDAO;
import mx.ipn.mcpserver.dao.InscripcionDAO;
import mx.ipn.mcpserver.dto.CargaAcademicaDTO;
import mx.ipn.mcpserver.dto.EvaluacionesDTO;
import mx.ipn.mcpserver.dto.MateriaCargaAcademicaDTO;
import mx.ipn.mcpserver.entity.EstadoInscripcion;
import mx.ipn.mcpserver.entity.Estudiante;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Consulta hibrida: inscripciones activas (MySQL) + evaluaciones (MongoDB). */
@Service
@RequiredArgsConstructor
public class CargaAcademicaService {

    private final EstudianteDAO estudianteDAO;
    private final InscripcionDAO inscripcionDAO;
    private final EvaluacionService evaluacionService;

    @Transactional(readOnly = true)
    public CargaAcademicaDTO findByBoletaAndPeriodo(String boleta, String periodo) {
        Estudiante estudiante = estudianteDAO.findByBoleta(boleta)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No existe un estudiante con la boleta " + boleta));

        List<MateriaCargaAcademicaDTO> materias = inscripcionDAO
                .findCargaAcademica(estudiante.getId(), periodo, EstadoInscripcion.ACTIVA);

        if (!materias.isEmpty()) {
            agregarEvaluaciones(materias, evaluacionService
                    .findByEstudianteIdAndPeriodo(estudiante.getId(), periodo));
        }

        return new CargaAcademicaDTO(
                estudiante.getId(),
                estudiante.getBoleta(),
                estudiante.getNombre(),
                periodo,
                materias);
    }

    //Por cada grupo-materia se toma el intento mas alto. Las materias sin evaluaciones se conservan.
    private void agregarEvaluaciones(List<MateriaCargaAcademicaDTO> materias, List<EvaluacionesDTO> evaluaciones) {
        Map<Integer, EvaluacionesDTO> porGrupoMateria = evaluaciones.stream()
                .collect(Collectors.toMap(
                        EvaluacionesDTO::getGrupoMateriaId,
                        Function.identity(),
                        BinaryOperator.maxBy((a, b) -> Integer.compare(a.getIntento(), b.getIntento()))));

        for (MateriaCargaAcademicaDTO materia : materias) {
            EvaluacionesDTO evaluacion = porGrupoMateria.get(materia.getGrupoMateriaId());
            if (evaluacion != null) {
                materia.setIntento(evaluacion.getIntento());
                materia.setCalificacionFinal(evaluacion.getCalificacionFinal());
                materia.setEvaluaciones(evaluacion.getEvaluaciones());
            }
        }
    }
}
