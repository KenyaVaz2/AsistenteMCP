package mx.ipn.mcpserver.controller;

import mx.ipn.mcpserver.dto.EnvioCorreoDTO;
import mx.ipn.mcpserver.exception.CorreoException;
import mx.ipn.mcpserver.exception.GlobalExceptionHandler;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import mx.ipn.mcpserver.service.CorreoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class CorreoControllerTest {

    @Mock
    private CorreoService correoService;

    private MockMvc mvc;

    @BeforeEach
    void crearMvc() {
        mvc = MockMvcBuilders.standaloneSetup(new CorreoController(correoService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void enviarResponde200ConElResultado() throws Exception {
        when(correoService.enviarExpediente("2030")).thenReturn(
                new EnvioCorreoDTO("2030", "a@correo.com", "Asunto", "expediente_2030.pdf", "Enviado"));

        mvc.perform(post("/estudiantes/2030/enviarExpediente"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.destinatario").value("a@correo.com"))
                .andExpect(jsonPath("$.archivo").value("expediente_2030.pdf"));
    }

    @Test
    void erroresDeCorreoRespondenConSuEstadoYCodigo() throws Exception {
        when(correoService.enviarExpediente("2030")).thenThrow(
                new CorreoException(HttpStatus.BAD_GATEWAY, "CORREO_AUTENTICACION", "rechazado"));

        mvc.perform(post("/estudiantes/2030/enviarExpediente"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.codigo").value("CORREO_AUTENTICACION"));
    }

    @Test
    void estudianteInexistenteResponde404() throws Exception {
        when(correoService.enviarExpediente("0000")).thenThrow(new ResourceNotFoundException("no existe"));

        mvc.perform(post("/estudiantes/0000/enviarExpediente"))
                .andExpect(status().isNotFound());
    }
}
