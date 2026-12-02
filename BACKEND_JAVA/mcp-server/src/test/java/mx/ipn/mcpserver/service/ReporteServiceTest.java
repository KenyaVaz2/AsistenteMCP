package mx.ipn.mcpserver.service;

import mx.ipn.mcpserver.dao.GrupoDAO;
import mx.ipn.mcpserver.dao.InscripcionDAO;
import mx.ipn.mcpserver.dao.MateriaDAO;
import mx.ipn.mcpserver.dao.ProfesorDAO;
import mx.ipn.mcpserver.dto.ArchivoContenidoDTO;
import mx.ipn.mcpserver.dto.ArchivoDTO;
import mx.ipn.mcpserver.dto.CargaAcademicaDTO;
import mx.ipn.mcpserver.dto.EstudianteDTO;
import mx.ipn.mcpserver.dto.ExpedienteDTO;
import mx.ipn.mcpserver.dto.HistorialDTO;
import mx.ipn.mcpserver.dto.MateriaHistorialDTO;
import mx.ipn.mcpserver.dto.PeriodoHistorialDTO;
import mx.ipn.mcpserver.dto.ReporteExpedienteDTO;
import mx.ipn.mcpserver.entity.EstadoInscripcion;
import mx.ipn.mcpserver.entity.Materia;
import mx.ipn.mcpserver.exception.BadRequestException;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    @Mock
    private ExpedienteService expedienteService;
    @Mock
    private CargaAcademicaService cargaAcademicaService;
    @Mock
    private ArchivoService archivoService;
    @Mock
    private ExpedientePdfService pdfService;
    @Mock
    private InscripcionDAO inscripcionDAO;
    @Mock
    private MateriaDAO materiaDAO;
    @Mock
    private GrupoDAO grupoDAO;
    @Mock
    private ProfesorDAO profesorDAO;

    @InjectMocks
    private ReporteService service;

    private static final byte[] PDF = {'%', 'P', 'D', 'F'};

    @Test
    void generarNoGuardaNada() {
        estudianteCon(null);
        when(pdfService.generar(any())).thenReturn(PDF);

        ArchivoContenidoDTO pdf = service.generarExpediente(" 2030 ");

        assertThat(pdf.getNombre()).isEqualTo("expediente_2030.pdf");
        assertThat(pdf.getTipoMime()).isEqualTo("application/pdf");
        assertThat(pdf.getContenido()).isEqualTo(PDF);
        verifyNoInteractions(archivoService);
    }

    @Test
    void guardarUsaElModuloDeArchivosConElPdfGenerado() {
        estudianteCon(null);
        when(pdfService.generar(any())).thenReturn(PDF);
        ArchivoDTO guardado = new ArchivoDTO(9, "expediente_2030.pdf", "application/pdf", 4L, LocalDateTime.now());
        when(archivoService.guardar("2030", "expediente_2030.pdf", "application/pdf", PDF)).thenReturn(guardado);

        assertThat(service.guardarExpediente("2030")).isSameAs(guardado);
    }

    @Test
    void sinHistorialNiInscripcionesQuedaTodoVacioYSinPromedio() {
        estudianteCon(null);

        ReporteExpedienteDTO datos = datosDe("2030");

        assertThat(datos.getHistorial()).isEmpty();
        assertThat(datos.getPromedio()).isNull();
        assertThat(datos.getMateriasAprobadas()).isZero();
        assertThat(datos.getCreditosAprobados()).isZero();
        assertThat(datos.getMateriasEnCurso()).isEmpty();
        verifyNoInteractions(cargaAcademicaService, materiaDAO, grupoDAO, profesorDAO);
    }

    @Test
    void losPeriodosEnCursoSalenDeLasInscripcionesActivas() {
        estudianteCon(null);
        when(inscripcionDAO.findPeriodosByEstudianteIdAndEstado(7, EstadoInscripcion.ACTIVA))
                .thenReturn(List.of("2031-1", "2031-2"));
        when(cargaAcademicaService.findByBoletaAndPeriodo(eq("2030"), anyString())).thenAnswer(llamada ->
                new CargaAcademicaDTO(7, "2030", "Ana", llamada.getArgument(1), new ArrayList<>()));

        ReporteExpedienteDTO datos = datosDe("2030");

        assertThat(datos.getMateriasEnCurso()).extracting(CargaAcademicaDTO::getPeriodo)
                .containsExactly("2031-1", "2031-2");
    }

    @Test
    void elPromedioUsaElUltimoIntentoDeCadaMateriaEIncluyeReprobadas() {
        estudianteCon(new HistorialDTO(7, List.of(
                //Fuera de orden a proposito: el reporte ordena por periodo
                periodo("2025-2", 2, cursada(1, 8.0, "APROBADA", 2), cursada(3, 5.0, "REPROBADA", 1)),
                periodo("2025-1", 1, cursada(1, 4.0, "REPROBADA", 1), cursada(2, 9.0, "APROBADA", 1)))));
        when(materiaDAO.findAllById(any())).thenReturn(List.of(materia(1, 8), materia(2, 6), materia(3, 4)));

        ReporteExpedienteDTO datos = datosDe("2030");

        //(8 + 9 + 5) / 3
        assertThat(datos.getPromedio()).isEqualByComparingTo("7.33");
        assertThat(datos.getMateriasAprobadas()).isEqualTo(2);
        assertThat(datos.getCreditosAprobados()).isEqualTo(14);
        assertThat(datos.getHistorial()).hasSize(4);
        assertThat(datos.getHistorial().get(0).getPeriodo()).isEqualTo("2025-1");
        assertThat(datos.getHistorial().get(0).getClaveMateria()).isEqualTo("M1");
    }

    @Test
    void unaMateriaSinCatalogoOSinCalificacionNoRompeElReporte() {
        estudianteCon(new HistorialDTO(7, List.of(periodo("2025-1", 1, cursada(99, null, "APROBADA", 1)))));

        ReporteExpedienteDTO datos = datosDe("2030");

        assertThat(datos.getHistorial().get(0).getMateria()).isEqualTo("Materia no encontrada (ID 99)");
        assertThat(datos.getHistorial().get(0).getProfesor()).isNull();
        assertThat(datos.getPromedio()).isNull();
        assertThat(datos.getCreditosAprobados()).isZero();
    }

    @Test
    void estudianteInexistenteNoGeneraNiGuarda() {
        when(expedienteService.findByBoleta("0000")).thenThrow(new ResourceNotFoundException("no existe"));

        assertThatThrownBy(() -> service.guardarExpediente("0000")).isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(pdfService, archivoService);
    }

    @Test
    void boletaEnBlancoEsInvalida() {
        assertThatThrownBy(() -> service.generarExpediente("  ")).isInstanceOf(BadRequestException.class);
        verifyNoInteractions(expedienteService);
    }

    private ReporteExpedienteDTO datosDe(String boleta) {
        when(pdfService.generar(any())).thenReturn(PDF);
        service.generarExpediente(boleta);
        ArgumentCaptor<ReporteExpedienteDTO> datos = ArgumentCaptor.forClass(ReporteExpedienteDTO.class);
        verify(pdfService).generar(datos.capture());
        return datos.getValue();
    }

    private void estudianteCon(HistorialDTO historial) {
        EstudianteDTO estudiante = new EstudianteDTO();
        estudiante.setId(7);
        estudiante.setBoleta("2030");
        estudiante.setNombre("Ana");
        when(expedienteService.findByBoleta("2030")).thenReturn(new ExpedienteDTO(estudiante, historial));
    }

    private PeriodoHistorialDTO periodo(String periodo, int semestre, MateriaHistorialDTO... materias) {
        return new PeriodoHistorialDTO(periodo, semestre, Arrays.asList(materias));
    }

    private MateriaHistorialDTO cursada(int materiaId, Double calificacion, String estado, int intento) {
        return new MateriaHistorialDTO(1, materiaId, 1, 1, calificacion, estado, "ORDINARIO", intento, null, null);
    }

    private Materia materia(int id, int creditos) {
        Materia materia = new Materia();
        materia.setId(id);
        materia.setClave("M" + id);
        materia.setNombre("Materia " + id);
        materia.setCreditos(creditos);
        return materia;
    }
}
