package mx.ipn.mcpserver.service;

import mx.ipn.mcpserver.dao.EstudianteDAO;
import mx.ipn.mcpserver.dao.InscripcionDAO;
import mx.ipn.mcpserver.dto.CargaAcademicaDTO;
import mx.ipn.mcpserver.dto.EvaluacionesDTO;
import mx.ipn.mcpserver.dto.MateriaCargaAcademicaDTO;
import mx.ipn.mcpserver.entity.EstadoInscripcion;
import mx.ipn.mcpserver.entity.Estudiante;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CargaAcademicaServiceTest {

    @Mock
    private EstudianteDAO estudianteDAO;
    @Mock
    private InscripcionDAO inscripcionDAO;
    @Mock
    private EvaluacionService evaluacionService;
    @InjectMocks
    private CargaAcademicaService service;

    @Test
    void usaElIntentoMasAltoYConservaMateriasSinEvaluaciones() {
        Estudiante estudiante = new Estudiante();
        estudiante.setId(3);
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante));
        when(inscripcionDAO.findCargaAcademica(3, "2026-2", EstadoInscripcion.ACTIVA))
                .thenReturn(List.of(materia(25), materia(26)));
        when(evaluacionService.findByEstudianteIdAndPeriodo(3, "2026-2"))
                .thenReturn(List.of(evaluacion(25, 1, 5.0), evaluacion(25, 2, 9.0)));

        CargaAcademicaDTO carga = service.findByBoletaAndPeriodo("2030", "2026-2");

        assertThat(carga.getMaterias().get(0).getIntento()).isEqualTo(2);
        assertThat(carga.getMaterias().get(0).getCalificacionFinal()).isEqualTo(9.0);
        assertThat(carga.getMaterias().get(1).getIntento()).isNull();
        assertThat(carga.getMaterias().get(1).getEvaluaciones()).isEmpty();
    }

    private MateriaCargaAcademicaDTO materia(int grupoMateriaId) {
        return new MateriaCargaAcademicaDTO(grupoMateriaId, 1, "C", "M", 8, "G", "E", "P", 40);
    }

    private EvaluacionesDTO evaluacion(int grupoMateriaId, int intento, double calificacionFinal) {
        EvaluacionesDTO dto = new EvaluacionesDTO();
        dto.setGrupoMateriaId(grupoMateriaId);
        dto.setIntento(intento);
        dto.setCalificacionFinal(calificacionFinal);
        dto.setEvaluaciones(List.of());
        return dto;
    }
}
