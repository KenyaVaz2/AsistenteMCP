package mx.ipn.mcpserver.service;

import jakarta.validation.Validation;
import mx.ipn.mcpserver.dao.EvaluacionMateriaDAO;
import mx.ipn.mcpserver.document.EvaluacionMateria;
import mx.ipn.mcpserver.dto.ComponenteEvaluacionDTO;
import mx.ipn.mcpserver.dto.RegistrarEvaluacionDTO;
import mx.ipn.mcpserver.exception.BadRequestException;
import mx.ipn.mcpserver.exception.DuplicateResourceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EvaluacionServiceTest {

    @Mock
    private EvaluacionMateriaDAO evaluacionDAO;

    private EvaluacionService service;

    @BeforeEach
    void crearServicio() {
        service = new EvaluacionService(evaluacionDAO,
                new ValidadorDTO(Validation.buildDefaultValidatorFactory().getValidator()));
    }

    @Test
    void registrarNormalizaTextosYNoCalculaLaCalificacionFinal() {
        service.registrarEvaluacion(solicitud(componente(" TAREA ", 8.0)));

        ArgumentCaptor<EvaluacionMateria> guardado = ArgumentCaptor.forClass(EvaluacionMateria.class);
        verify(evaluacionDAO).insert(guardado.capture());
        assertThat(guardado.getValue().getPeriodo()).isEqualTo("2026-2");
        assertThat(guardado.getValue().getCalificacionFinal()).isNull();
        assertThat(guardado.getValue().getEvaluaciones().getFirst().getTipo()).isEqualTo("TAREA");
        verify(evaluacionDAO, never()).save(any());
    }

    @Test
    void registrarValidaIdsPeriodoYComponentes() {
        RegistrarEvaluacionDTO sinId = solicitud(componente("TAREA", 8.0));
        sinId.setEstudianteId(0);
        assertThatThrownBy(() -> service.registrarEvaluacion(sinId))
                .hasMessage("Los IDs y el intento deben ser enteros positivos.");

        RegistrarEvaluacionDTO periodo = solicitud(componente("TAREA", 8.0));
        periodo.setPeriodo("2026");
        assertThatThrownBy(() -> service.registrarEvaluacion(periodo))
                .hasMessage("El periodo debe tener formato YYYY-1 o YYYY-2.");

        assertThatThrownBy(() -> service.registrarEvaluacion(solicitud(componente("OTRA_COSA", 8.0))))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.registrarEvaluacion(solicitud(componente("TAREA", 10.5))))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(evaluacionDAO);
    }

    @Test
    void registrarTraduceElDuplicado() {
        when(evaluacionDAO.insert(any(EvaluacionMateria.class))).thenThrow(new DuplicateKeyException("E11000"));

        assertThatThrownBy(() -> service.registrarEvaluacion(solicitud(componente("TAREA", 8.0))))
                .isInstanceOf(DuplicateResourceException.class)
                .hasFieldOrPropertyWithValue("codigo", "DUPLICADO")
                .hasMessageNotContaining("E11000");
    }

    private RegistrarEvaluacionDTO solicitud(ComponenteEvaluacionDTO componente) {
        return new RegistrarEvaluacionDTO(3, 25, 9, 7, 43, " 2026-2 ", 1, List.of(componente), null);
    }

    private ComponenteEvaluacionDTO componente(String tipo, double calificacion) {
        return new ComponenteEvaluacionDTO(tipo, "Tarea 1", calificacion,
                OffsetDateTime.parse("2026-09-16T12:00:00Z"), null, null, Map.of("nota", 1.5), null);
    }
}
