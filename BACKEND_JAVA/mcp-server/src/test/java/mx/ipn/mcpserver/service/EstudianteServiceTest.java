package mx.ipn.mcpserver.service;

import jakarta.validation.Validation;
import mx.ipn.mcpserver.dao.EstudianteDAO;
import mx.ipn.mcpserver.dao.InscripcionDAO;
import mx.ipn.mcpserver.dao.ProgramaAcademicoDAO;
import mx.ipn.mcpserver.dto.ActualizarEstudianteDTO;
import mx.ipn.mcpserver.dto.EstudianteDTO;
import mx.ipn.mcpserver.dto.RegistrarEstudianteDTO;
import mx.ipn.mcpserver.entity.Estudiante;
import mx.ipn.mcpserver.entity.ProgramaAcademico;
import mx.ipn.mcpserver.exception.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EstudianteServiceTest {

    @Mock
    private EstudianteDAO estudianteDAO;
    @Mock
    private ProgramaAcademicoDAO programaAcademicoDAO;
    @Mock
    private InscripcionDAO inscripcionDAO;

    private EstudianteService service;

    @BeforeEach
    void crearServicio() {
        ValidadorDTO validador = new ValidadorDTO(Validation.buildDefaultValidatorFactory().getValidator());
        service = new EstudianteService(estudianteDAO, programaAcademicoDAO, inscripcionDAO, validador);
    }

    @Test
    void registrarRecortaEspaciosYResuelveProgramaPorClave() {
        when(programaAcademicoDAO.findByClave("ISC")).thenReturn(Optional.of(programa(1, "ISC")));
        when(estudianteDAO.saveAndFlush(any())).thenAnswer(llamada -> llamada.getArgument(0));

        EstudianteDTO respuesta = service.registrarEstudiante(new RegistrarEstudianteDTO(
                " Ana ", " 2030 ", " ana@alumno.mx ", " 55 ", " ISC "));

        assertThat(respuesta.getNombre()).isEqualTo("Ana");
        assertThat(respuesta.getBoleta()).isEqualTo("2030");
        verify(programaAcademicoDAO, never()).findByNombre(any());
    }

    @Test
    void registrarReportaPrimeroElPrimerCampoInvalidoYAlFinalElCorreo() {
        assertThatThrownBy(() -> service.registrarEstudiante(
                new RegistrarEstudianteDTO("", "", "malo", "1", "ISC")))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("El dato boleta es obligatorio.");
        assertThatThrownBy(() -> service.registrarEstudiante(
                new RegistrarEstudianteDTO("Ana", "1", "malo", "", "ISC")))
                .hasMessage("El dato telefono es obligatorio.");
        verifyNoInteractions(estudianteDAO);
    }

    @Test
    void registrarRechazaNombreDeProgramaAmbiguo() {
        when(programaAcademicoDAO.findByClave("Datos")).thenReturn(Optional.empty());
        when(programaAcademicoDAO.findByNombre("Datos"))
                .thenReturn(List.of(programa(1, "A"), programa(2, "B")));

        assertThatThrownBy(() -> service.registrarEstudiante(
                new RegistrarEstudianteDTO("Ana", "1", "a@b.mx", "55", "Datos")))
                .isInstanceOf(ProgramaAcademicoAmbiguoException.class);
        verify(estudianteDAO, never()).saveAndFlush(any());
    }

    @Test
    void registrarTraduceElConflictoConcurrente() {
        when(programaAcademicoDAO.findByClave("ISC")).thenReturn(Optional.of(programa(1, "ISC")));
        when(estudianteDAO.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("uk"));

        assertThatThrownBy(() -> service.registrarEstudiante(
                new RegistrarEstudianteDTO("Ana", "1", "a@b.mx", "55", "ISC")))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageNotContaining("uk");
    }

    @Test
    void actualizarSoloModificaLosCamposProporcionados() {
        Estudiante estudiante = estudiante();
        when(estudianteDAO.findByBoletaParaModificar("2030")).thenReturn(Optional.of(estudiante));
        when(programaAcademicoDAO.findById(1)).thenReturn(Optional.of(programa(1, "ISC")));

        service.actualizarEstudiante("2030", new ActualizarEstudianteDTO(" Nuevo ", null, null, null));

        assertThat(estudiante.getNombre()).isEqualTo("Nuevo");
        assertThat(estudiante.getCorreo()).isEqualTo("ana@alumno.mx");
        assertThat(estudiante.getTelefono()).isEqualTo("55");
        assertThat(estudiante.getBoleta()).isEqualTo("2030");
        assertThat(estudiante.getId()).isEqualTo(7);
        assertThat(estudiante.getProgramaAcademicoId()).isEqualTo(1);
        verify(estudianteDAO).flush();
    }

    @Test
    void actualizarExigeAlMenosUnCampoNoVacio() {
        assertThatThrownBy(() -> service.actualizarEstudiante("2030", new ActualizarEstudianteDTO()))
                .hasFieldOrPropertyWithValue("codigo", "SIN_CAMPOS");
        assertThatThrownBy(() -> service.actualizarEstudiante("2030",
                new ActualizarEstudianteDTO("   ", null, null, null)))
                .hasMessage("El dato nombre no puede estar vacío.");
        verifyNoInteractions(estudianteDAO);
    }

    @Test
    void actualizarRechazaTelefonoDeOtroEstudiante() {
        when(estudianteDAO.findByBoletaParaModificar("2030")).thenReturn(Optional.of(estudiante()));
        when(estudianteDAO.existsByTelefonoAndIdNot("66", 7)).thenReturn(true);

        assertThatThrownBy(() -> service.actualizarEstudiante("2030",
                new ActualizarEstudianteDTO(null, null, "66", null)))
                .hasFieldOrPropertyWithValue("codigo", "TELEFONO_DUPLICADO");
        verify(estudianteDAO, never()).flush();
    }

    @Test
    void eliminarRechazaEstudiantesConInscripciones() {
        when(estudianteDAO.findByBoletaParaModificar("2030")).thenReturn(Optional.of(estudiante()));
        when(inscripcionDAO.existsByEstudianteId(7)).thenReturn(true);

        assertThatThrownBy(() -> service.eliminarEstudiante("2030"))
                .isInstanceOf(IntegridadReferencialException.class);
        verify(estudianteDAO, never()).delete(any(Estudiante.class));
    }

    @Test
    void eliminarDevuelveElEstudianteEliminado() {
        Estudiante estudiante = estudiante();
        when(estudianteDAO.findByBoletaParaModificar("2030")).thenReturn(Optional.of(estudiante));
        when(programaAcademicoDAO.findById(1)).thenReturn(Optional.of(programa(1, "ISC")));

        assertThat(service.eliminarEstudiante(" 2030 ").getId()).isEqualTo(7);
        verify(estudianteDAO).delete(estudiante);
    }

    @Test
    void eliminarInexistente() {
        when(estudianteDAO.findByBoletaParaModificar("0")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.eliminarEstudiante("0"))
                .hasFieldOrPropertyWithValue("codigo", "ESTUDIANTE_NO_ENCONTRADO");
    }

    private Estudiante estudiante() {
        Estudiante estudiante = new Estudiante();
        estudiante.setId(7);
        estudiante.setBoleta("2030");
        estudiante.setNombre("Ana");
        estudiante.setCorreo("ana@alumno.mx");
        estudiante.setTelefono("55");
        estudiante.setProgramaAcademicoId(1);
        return estudiante;
    }

    private ProgramaAcademico programa(int id, String clave) {
        ProgramaAcademico programa = new ProgramaAcademico();
        programa.setId(id);
        programa.setClave(clave);
        programa.setNombre("Programa " + clave);
        return programa;
    }
}
