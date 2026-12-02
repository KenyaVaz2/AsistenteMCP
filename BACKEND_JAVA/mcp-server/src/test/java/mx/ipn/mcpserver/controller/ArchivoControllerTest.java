package mx.ipn.mcpserver.controller;

import mx.ipn.mcpserver.dto.ArchivoContenidoDTO;
import mx.ipn.mcpserver.dto.ArchivoDTO;
import mx.ipn.mcpserver.exception.ArchivoDemasiadoGrandeException;
import mx.ipn.mcpserver.exception.GlobalExceptionHandler;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import mx.ipn.mcpserver.service.ArchivoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Estados HTTP, cabeceras y cuerpo de los endpoints de archivos, con el Service simulado. */
@ExtendWith(MockitoExtension.class)
class ArchivoControllerTest {

    @Mock
    private ArchivoService archivoService;

    private MockMvc mvc;

    @BeforeEach
    void crearMvc() {
        mvc = MockMvcBuilders.standaloneSetup(new ArchivoController(archivoService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void subirResponde201ConLosMetadatos() throws Exception {
        MockMultipartFile archivo = new MockMultipartFile("archivo", "a.pdf", "application/pdf", new byte[]{1});
        when(archivoService.subir(eq("2030"), any())).thenReturn(
                new ArchivoDTO(5, "a.pdf", "application/pdf", 1L, LocalDateTime.of(2026, 12, 2, 10, 0)));

        mvc.perform(multipart("/estudiantes/2030/archivos").file(archivo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.nombre").value("a.pdf"))
                .andExpect(jsonPath("$.tipoMime").value("application/pdf"))
                .andExpect(jsonPath("$.tamano").value(1))
                .andExpect(jsonPath("$.contenido").doesNotExist());
    }

    @Test
    void subirSinLaParteArchivoResponde400() throws Exception {
        mvc.perform(multipart("/estudiantes/2030/archivos"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void subirUnArchivoDemasiadoGrandeResponde413() throws Exception {
        when(archivoService.subir(eq("2030"), any())).thenThrow(new ArchivoDemasiadoGrandeException("excede"));

        mvc.perform(multipart("/estudiantes/2030/archivos").file(new MockMultipartFile("archivo", "a.pdf", "application/pdf", new byte[]{1})))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.codigo").value("ARCHIVO_DEMASIADO_GRANDE"));
    }

    @Test
    void elLimiteDelServidorTambienResponde413() throws Exception {
        when(archivoService.subir(eq("2030"), any())).thenThrow(new MaxUploadSizeExceededException(10));

        mvc.perform(multipart("/estudiantes/2030/archivos").file(new MockMultipartFile("archivo", "a.pdf", "application/pdf", new byte[]{1})))
                .andExpect(status().isContentTooLarge())
                .andExpect(jsonPath("$.codigo").value("ARCHIVO_DEMASIADO_GRANDE"));
    }

    @Test
    void subirDeUnEstudianteInexistenteResponde404() throws Exception {
        when(archivoService.subir(eq("9999"), any())).thenThrow(new ResourceNotFoundException("ESTUDIANTE_NO_ENCONTRADO", "No existe"));

        mvc.perform(multipart("/estudiantes/9999/archivos").file(new MockMultipartFile("archivo", "a.pdf", "application/pdf", new byte[]{1})))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("ESTUDIANTE_NO_ENCONTRADO"));
    }

    @Test
    void listarDevuelveUnArregloSinContenidoBinario() throws Exception {
        when(archivoService.listar("2030")).thenReturn(List.of(
                new ArchivoDTO(2, "b.png", "image/png", 10L, LocalDateTime.of(2026, 12, 2, 10, 0)),
                new ArchivoDTO(1, "a.pdf", "application/pdf", 20L, LocalDateTime.of(2026, 12, 1, 9, 0))));

        mvc.perform(get("/estudiantes/2030/archivos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[0].contenido").doesNotExist())
                .andExpect(jsonPath("$[1].nombre").value("a.pdf"));
    }

    @Test
    void listarSinArchivosDevuelveArregloVacio() throws Exception {
        when(archivoService.listar("2030")).thenReturn(List.of());

        mvc.perform(get("/estudiantes/2030/archivos"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void descargarEnviaElContenidoYLasCabecerasDeDescarga() throws Exception {
        when(archivoService.descargar("2030", 5)).thenReturn(new ArchivoContenidoDTO("constancia.pdf", "application/pdf", new byte[]{1, 2, 3}));

        mvc.perform(get("/estudiantes/2030/archivos/5/descargar"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"constancia.pdf\"; filename*=UTF-8''constancia.pdf"))
                .andExpect(header().longValue(HttpHeaders.CONTENT_LENGTH, 3))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(new byte[]{1, 2, 3}));
    }

    @Test
    void descargarCodificaEnUtf8LosNombresConAcentos() throws Exception {
        when(archivoService.descargar("2030", 5)).thenReturn(new ArchivoContenidoDTO("Matrícula.png", "image/png", new byte[]{1}));

        mvc.perform(get("/estudiantes/2030/archivos/5/descargar"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"Matricula.png\"; filename*=UTF-8''Matr%C3%ADcula.png"));
    }

    @Test
    void descargarUnArchivoAjenoResponde404() throws Exception {
        when(archivoService.descargar("2030", 5)).thenThrow(new ResourceNotFoundException("ARCHIVO_NO_ENCONTRADO", "No existe"));

        mvc.perform(get("/estudiantes/2030/archivos/5/descargar"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("ARCHIVO_NO_ENCONTRADO"));
    }

    @Test
    void eliminarResponde200ConLosMetadatosYElIdDebeSerNumerico() throws Exception {
        when(archivoService.eliminar("2030", 5)).thenReturn(new ArchivoDTO(5, "a.pdf", "application/pdf", 1L, null));

        mvc.perform(delete("/estudiantes/2030/archivos/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
        mvc.perform(delete("/estudiantes/2030/archivos/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void eliminarUnArchivoAjenoResponde404() throws Exception {
        when(archivoService.eliminar("2030", 5)).thenThrow(new ResourceNotFoundException("ARCHIVO_NO_ENCONTRADO", "No existe"));

        mvc.perform(delete("/estudiantes/2030/archivos/5"))
                .andExpect(status().isNotFound());
    }
}
