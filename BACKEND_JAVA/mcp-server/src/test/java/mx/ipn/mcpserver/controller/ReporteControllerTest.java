package mx.ipn.mcpserver.controller;

import mx.ipn.mcpserver.dto.ArchivoContenidoDTO;
import mx.ipn.mcpserver.dto.ArchivoDTO;
import mx.ipn.mcpserver.exception.GlobalExceptionHandler;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import mx.ipn.mcpserver.service.ReporteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Estados HTTP y cabeceras de los endpoints del reporte, con el Service simulado. */
@ExtendWith(MockitoExtension.class)
class ReporteControllerTest {

    @Mock
    private ReporteService reporteService;

    private MockMvc mvc;

    @BeforeEach
    void crearMvc() {
        mvc = MockMvcBuilders.standaloneSetup(new ReporteController(reporteService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void descargarDevuelveElPdfComoAdjuntoYNoGuarda() throws Exception {
        byte[] pdf = {'%', 'P', 'D', 'F'};
        when(reporteService.generarExpediente("2030"))
                .thenReturn(new ArchivoContenidoDTO("expediente_2030.pdf", "application/pdf", pdf));

        mvc.perform(get("/estudiantes/2030/reporte"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(content().bytes(pdf))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.containsString("attachment")))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.containsString("expediente_2030.pdf")))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"));

        verify(reporteService).generarExpediente("2030");
        verifyNoMoreInteractions(reporteService);
    }

    @Test
    void guardarResponde201ConLosMetadatos() throws Exception {
        when(reporteService.guardarExpediente("2030")).thenReturn(
                new ArchivoDTO(4, "expediente_2030.pdf", "application/pdf", 10L, LocalDateTime.of(2026, 12, 2, 10, 0)));

        mvc.perform(post("/estudiantes/2030/reporte/guardar"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.nombre").value("expediente_2030.pdf"));
    }

    @Test
    void estudianteInexistenteResponde404() throws Exception {
        when(reporteService.generarExpediente("0000")).thenThrow(new ResourceNotFoundException("no existe"));

        mvc.perform(get("/estudiantes/0000/reporte"))
                .andExpect(status().isNotFound());
    }
}
