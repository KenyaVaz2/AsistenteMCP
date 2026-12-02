package mx.ipn.mcpserver.service;

import mx.ipn.mcpserver.dao.ArchivoDAO;
import mx.ipn.mcpserver.dao.EstudianteDAO;
import mx.ipn.mcpserver.dto.ArchivoContenidoDTO;
import mx.ipn.mcpserver.dto.ArchivoDTO;
import mx.ipn.mcpserver.entity.Archivo;
import mx.ipn.mcpserver.entity.Estudiante;
import mx.ipn.mcpserver.exception.ArchivoDemasiadoGrandeException;
import mx.ipn.mcpserver.exception.BadRequestException;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ArchivoServiceTest {

    @Mock
    private ArchivoDAO archivoDAO;
    @Mock
    private EstudianteDAO estudianteDAO;

    private ArchivoService service;

    @BeforeEach
    void crearServicio() {
        service = new ArchivoService(archivoDAO, estudianteDAO, DataSize.ofBytes(100));
    }

    @Test
    void guardarAlmacenaUnContenidoGeneradoEnMemoria() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));
        when(archivoDAO.save(any())).thenAnswer(llamada -> llamada.getArgument(0));

        ArchivoDTO respuesta = service.guardar("2030", "expediente_2030.pdf", "application/pdf", new byte[]{1, 2});

        assertThat(respuesta.getNombre()).isEqualTo("expediente_2030.pdf");
        assertThat(respuesta.getTipoMime()).isEqualTo("application/pdf");
        assertThat(respuesta.getTamano()).isEqualTo(2L);
        assertThat(respuesta.getFechaSubida()).isNotNull();
    }

    @Test
    void guardarAplicaLasMismasValidacionesQueSubir() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));

        assertThatThrownBy(() -> service.guardar("2030", "a.pdf", "application/pdf", new byte[0]))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.guardar("2030", "a.txt", "text/plain", new byte[]{1}))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.guardar("2030", "a.pdf", "application/pdf", new byte[101]))
                .isInstanceOf(ArchivoDemasiadoGrandeException.class);
        verify(archivoDAO, never()).save(any());
    }

    @Test
    void subirGuardaElArchivoYDevuelveSoloMetadatos() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));
        when(archivoDAO.save(any())).thenAnswer(llamada -> {
            Archivo guardado = llamada.getArgument(0);
            guardado.setId(5);
            return guardado;
        });
        byte[] contenido = {1, 2, 3, 4};

        ArchivoDTO respuesta = service.subir(" 2030 ", new MockMultipartFile("archivo", "constancia.pdf", "application/pdf", contenido));

        assertThat(respuesta.getId()).isEqualTo(5);
        assertThat(respuesta.getNombre()).isEqualTo("constancia.pdf");
        assertThat(respuesta.getTipoMime()).isEqualTo("application/pdf");
        assertThat(respuesta.getTamano()).isEqualTo(4L);
        assertThat(respuesta.getFechaSubida()).isNotNull();

        ArgumentCaptor<Archivo> captor = ArgumentCaptor.forClass(Archivo.class);
        verify(archivoDAO).save(captor.capture());
        assertThat(captor.getValue().getContenido()).containsExactly(contenido);
        assertThat(captor.getValue().getEstudiante().getId()).isEqualTo(7);
    }

    @Test
    void subirAceptaPdfJpegYPngIgnorandoMayusculasYParametros() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));
        when(archivoDAO.save(any())).thenAnswer(llamada -> llamada.getArgument(0));

        for (String tipo : List.of("application/pdf", "image/jpeg", "IMAGE/PNG", "image/png; charset=binary")) {
            ArchivoDTO respuesta = service.subir("2030", new MockMultipartFile("archivo", "a", tipo, new byte[]{1}));
            assertThat(respuesta.getTipoMime()).isIn("application/pdf", "image/jpeg", "image/png");
        }
    }

    @Test
    void subirRechazaTiposNoPermitidos() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));

        for (String tipo : List.of("text/plain", "image/gif", "application/zip", "application/octet-stream", "")) {
            assertThatThrownBy(() -> service.subir("2030", new MockMultipartFile("archivo", "a", tipo, new byte[]{1})))
                    .isInstanceOf(BadRequestException.class)
                    .hasFieldOrPropertyWithValue("codigo", "TIPO_NO_PERMITIDO");
        }
        verify(archivoDAO, never()).save(any());
    }

    @Test
    void subirRechazaArchivoSinContentType() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));

        assertThatThrownBy(() -> service.subir("2030", new MockMultipartFile("archivo", "a.pdf", null, new byte[]{1})))
                .hasFieldOrPropertyWithValue("codigo", "TIPO_NO_PERMITIDO");
    }

    @Test
    void subirRechazaArchivoVacioONulo() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));

        assertThatThrownBy(() -> service.subir("2030", new MockMultipartFile("archivo", "a.pdf", "application/pdf", new byte[0])))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("codigo", "ARCHIVO_VACIO");
        assertThatThrownBy(() -> service.subir("2030", null))
                .hasFieldOrPropertyWithValue("codigo", "ARCHIVO_VACIO");
        verify(archivoDAO, never()).save(any());
    }

    @Test
    void subirPermiteExactamenteElLimiteYRechazaUnByteMas() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));
        when(archivoDAO.save(any())).thenAnswer(llamada -> llamada.getArgument(0));

        assertThat(service.subir("2030", new MockMultipartFile("archivo", "a.pdf", "application/pdf", new byte[100])).getTamano())
                .isEqualTo(100L);
        assertThatThrownBy(() -> service.subir("2030", new MockMultipartFile("archivo", "a.pdf", "application/pdf", new byte[101])))
                .isInstanceOf(ArchivoDemasiadoGrandeException.class)
                .hasFieldOrPropertyWithValue("codigo", "ARCHIVO_DEMASIADO_GRANDE");
    }

    @Test
    void subirExigeQueElEstudianteExista() {
        when(estudianteDAO.findByBoleta("9999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.subir("9999", new MockMultipartFile("archivo", "a.pdf", "application/pdf", new byte[]{1})))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasFieldOrPropertyWithValue("codigo", "ESTUDIANTE_NO_ENCONTRADO");
        verify(archivoDAO, never()).save(any());
    }

    @Test
    void laBoletaEnBlancoOMuyLargaSeRechaza() {
        assertThatThrownBy(() -> service.listar("  ")).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.listar(null)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.listar("1".repeat(21))).isInstanceOf(BadRequestException.class);
        verifyNoInteractions(estudianteDAO);
    }

    @Test
    void subirLimpiaElNombreDelArchivo() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));
        when(archivoDAO.save(any())).thenAnswer(llamada -> llamada.getArgument(0));

        assertThat(nombreGuardado("C:\\Users\\ana\\tesis.pdf")).isEqualTo("tesis.pdf");
        assertThat(nombreGuardado("../../etc/pasaporte.png")).isEqualTo("pasaporte.png");
        assertThat(nombreGuardado("a\r\nb.pdf")).isEqualTo("ab.pdf");
        assertThat(nombreGuardado(null)).isEqualTo("archivo");
        assertThat(nombreGuardado("   ")).isEqualTo("archivo");
        assertThat(nombreGuardado("x".repeat(300))).hasSize(255);
        assertThat(nombreGuardado("Constancia Matrícula.pdf")).isEqualTo("Constancia Matrícula.pdf");
    }

    @Test
    void listarDevuelveLosMetadatosDelEstudiante() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));
        List<ArchivoDTO> metadatos = List.of(new ArchivoDTO(2, "b.png", "image/png", 10L, null));
        when(archivoDAO.listarMetadatos(7)).thenReturn(metadatos);

        assertThat(service.listar("2030")).isSameAs(metadatos);
        verify(archivoDAO, never()).findAll();
    }

    @Test
    void listarSinArchivosDevuelveListaVacia() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));
        when(archivoDAO.listarMetadatos(7)).thenReturn(List.of());

        assertThat(service.listar("2030")).isEmpty();
    }

    @Test
    void listarExigeQueElEstudianteExista() {
        when(estudianteDAO.findByBoleta("9999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.listar("9999")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void descargarDevuelveElContenidoDeUnArchivoDelEstudiante() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));
        when(archivoDAO.findByIdAndEstudianteId(5, 7)).thenReturn(Optional.of(archivo(5, "x.png", "image/png", new byte[]{9, 8})));

        ArchivoContenidoDTO respuesta = service.descargar("2030", 5);

        assertThat(respuesta.getNombre()).isEqualTo("x.png");
        assertThat(respuesta.getTipoMime()).isEqualTo("image/png");
        assertThat(respuesta.getContenido()).containsExactly(9, 8);
    }

    @Test
    void descargarUnArchivoQueNoEsDelEstudianteEsNoEncontrado() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));
        when(archivoDAO.findByIdAndEstudianteId(5, 7)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.descargar("2030", 5))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasFieldOrPropertyWithValue("codigo", "ARCHIVO_NO_ENCONTRADO");
    }

    @Test
    void eliminarBorraElArchivoYDevuelveSusMetadatos() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));
        Archivo archivo = archivo(5, "x.pdf", "application/pdf", new byte[]{1, 2});
        when(archivoDAO.findByIdAndEstudianteId(5, 7)).thenReturn(Optional.of(archivo));

        ArchivoDTO eliminado = service.eliminar("2030", 5);

        assertThat(eliminado.getId()).isEqualTo(5);
        assertThat(eliminado.getNombre()).isEqualTo("x.pdf");
        verify(archivoDAO).delete(archivo);
    }

    @Test
    void eliminarUnArchivoQueNoEsDelEstudianteNoBorraNada() {
        when(estudianteDAO.findByBoleta("2030")).thenReturn(Optional.of(estudiante(7)));
        when(archivoDAO.findByIdAndEstudianteId(5, 7)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.eliminar("2030", 5)).isInstanceOf(ResourceNotFoundException.class);
        verify(archivoDAO, never()).delete(any());
    }

    private String nombreGuardado(String original) {
        return service.subir("2030", new MockMultipartFile("archivo", original, "application/pdf", new byte[]{1})).getNombre();
    }

    private Estudiante estudiante(int id) {
        Estudiante estudiante = new Estudiante();
        estudiante.setId(id);
        estudiante.setBoleta("2030");
        return estudiante;
    }

    private Archivo archivo(int id, String nombre, String tipo, byte[] contenido) {
        Archivo archivo = new Archivo();
        archivo.setId(id);
        archivo.setNombre(nombre);
        archivo.setTipoMime(tipo);
        archivo.setTamano((long) contenido.length);
        archivo.setContenido(contenido);
        return archivo;
    }
}
