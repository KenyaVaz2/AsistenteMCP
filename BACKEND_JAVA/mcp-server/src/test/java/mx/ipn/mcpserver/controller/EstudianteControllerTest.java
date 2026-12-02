package mx.ipn.mcpserver.controller;

import mx.ipn.mcpserver.dto.EstudianteDTO;
import mx.ipn.mcpserver.exception.DuplicateResourceException;
import mx.ipn.mcpserver.exception.GlobalExceptionHandler;
import mx.ipn.mcpserver.service.CorreoService;
import mx.ipn.mcpserver.service.EstudianteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** El correo de bienvenida solo se dispara cuando el registro REST tiene exito. */
@ExtendWith(MockitoExtension.class)
class EstudianteControllerTest {

    private static final String CUERPO = """
            {"boleta":"2030","nombre":"Ana","correo":"ana@correo.com","telefono":"55","programaAcademico":"ISC"}""";

    @Mock
    private EstudianteService estudianteService;
    @Mock
    private CorreoService correoService;

    private MockMvc mvc;

    @BeforeEach
    void crearMvc() {
        mvc = MockMvcBuilders.standaloneSetup(new EstudianteController(estudianteService, correoService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void unRegistroExitosoEnviaLaBienvenida() throws Exception {
        EstudianteDTO guardado = new EstudianteDTO();
        guardado.setBoleta("2030");
        when(estudianteService.registrarEstudiante(any())).thenReturn(guardado);

        mvc.perform(post("/estudiantes/registrarEstudiante").contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isCreated());

        verify(correoService).enviarBienvenida(guardado);
    }

    @Test
    void unRegistroRechazadoNoEnviaNada() throws Exception {
        when(estudianteService.registrarEstudiante(any()))
                .thenThrow(new DuplicateResourceException("BOLETA_DUPLICADA", "duplicada"));

        mvc.perform(post("/estudiantes/registrarEstudiante").contentType(MediaType.APPLICATION_JSON).content(CUERPO))
                .andExpect(status().isConflict());

        verifyNoInteractions(correoService);
    }
}
