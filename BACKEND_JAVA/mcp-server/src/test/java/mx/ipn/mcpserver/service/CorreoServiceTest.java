package mx.ipn.mcpserver.service;

import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import mx.ipn.mcpserver.dto.ArchivoContenidoDTO;
import mx.ipn.mcpserver.dto.EnvioCorreoDTO;
import mx.ipn.mcpserver.dto.EstudianteDTO;
import mx.ipn.mcpserver.exception.CorreoException;
import mx.ipn.mcpserver.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** El envio esta simulado: ninguna prueba manda correos reales. */
@ExtendWith(MockitoExtension.class)
class CorreoServiceTest {

    private static final byte[] PDF = {'%', 'P', 'D', 'F', '-', '1'};

    @Mock
    private JavaMailSender mailSender;
    @Mock
    private EstudianteService estudianteService;
    @Mock
    private ReporteService reporteService;

    @Test
    void enviaElExpedienteComoAdjuntoAlCorreoDelEstudiante() throws Exception {
        estudianteCon("sofia@correo.com");
        prepararEnvio();
        when(reporteService.generarExpediente("2030"))
                .thenReturn(new ArchivoContenidoDTO("expediente_2030.pdf", "application/pdf", PDF));

        EnvioCorreoDTO respuesta = servicio().enviarExpediente(" 2030 ");

        assertThat(respuesta.getDestinatario()).isEqualTo("sofia@correo.com");
        assertThat(respuesta.getArchivo()).isEqualTo("expediente_2030.pdf");
        MimeMessage enviado = enviado();
        assertThat(enviado.getRecipients(Message.RecipientType.TO)[0].toString()).isEqualTo("sofia@correo.com");
        assertThat(enviado.getFrom()[0].toString()).isEqualTo("sistema@correo.com");
        assertThat(enviado.getSubject()).isEqualTo("Tu expediente académico — AsistenteMCP");
        List<Part> partes = partes(enviado);
        assertThat((String) partes.get(0).getContent())
                .contains("Hola, Sofía:", "Adjuntamos tu expediente académico solicitado.",
                        "Saludos, equipo AsistenteMCP.");
        Part adjunto = partes.get(1);
        assertThat(adjunto.getFileName()).isEqualTo("expediente_2030.pdf");
        assertThat(adjunto.getDataHandler().getContentType()).isEqualTo("application/pdf");
        assertThat(adjunto.getInputStream().readAllBytes()).isEqualTo(PDF);
        //Enviar no guarda el expediente
        verify(reporteService, never()).guardarExpediente(any());
    }

    @Test
    void autenticacionRechazadaResponde502SinFiltrarDetalles() {
        fallaElEnvioCon(new MailAuthenticationException("535 detalle interno"));

        CorreoException error = catchThrowableOfType(CorreoException.class, () -> servicio().enviarExpediente("2030"));

        assertThat(error.getEstado()).isEqualTo(HttpStatus.BAD_GATEWAY);
        assertThat(error.getCodigo()).isEqualTo("CORREO_AUTENTICACION");
        assertThat(error.getMessage()).doesNotContain("535");
    }

    @Test
    void falloDeConexionResponde502() {
        fallaElEnvioCon(new MailSendException("tiempo agotado"));

        CorreoException error = catchThrowableOfType(CorreoException.class, () -> servicio().enviarExpediente("2030"));

        assertThat(error.getCodigo()).isEqualTo("CORREO_NO_ENVIADO");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "sin-arroba", "a@correo.com,b@correo.com", "sofia@alumno.mx", "Sofia@ALUMNO.MX"})
    void noEnviaACorreosInvalidosNiDeEjemplo(String correo) {
        estudianteCon(correo);

        CorreoException error = catchThrowableOfType(CorreoException.class, () -> servicio().enviarExpediente("2030"));

        assertThat(error.getEstado()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(error.getCodigo()).isEqualTo("CORREO_DESTINATARIO_INVALIDO");
        verifyNoInteractions(mailSender, reporteService);
    }

    @Test
    void sinCredencialesResponde503() {
        estudianteCon("sofia@correo.com");
        CorreoService sinClave = new CorreoService(mailSender, estudianteService, reporteService,
                "sistema@correo.com", "", "alumno.mx");

        CorreoException error = catchThrowableOfType(CorreoException.class, () -> sinClave.enviarExpediente("2030"));

        assertThat(error.getEstado()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        verifyNoInteractions(mailSender, reporteService);
    }

    @Test
    void estudianteInexistenteNoEnvia() {
        when(estudianteService.findByBoleta("2030")).thenThrow(new ResourceNotFoundException("no existe"));

        assertThatThrownBy(() -> servicio().enviarExpediente("2030")).isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(mailSender, reporteService);
    }

    @Test
    void laBienvenidaSeEnviaSinAdjunto() throws Exception {
        prepararEnvio();

        servicio().enviarBienvenida(estudiante("sofia@correo.com"));

        MimeMessage enviado = enviado();
        assertThat(enviado.getSubject()).isEqualTo("Bienvenido a AsistenteMCP");
        assertThat((String) enviado.getContent()).contains("Hola, Sofía:", "Boleta: 2030");
        verifyNoInteractions(reporteService);
    }

    @Test
    void unFalloEnLaBienvenidaNoSePropaga() {
        prepararEnvio();
        doThrow(new MailSendException("sin red")).when(mailSender).send(any(MimeMessage.class));

        servicio().enviarBienvenida(estudiante("sofia@correo.com"));
        servicio().enviarBienvenida(estudiante("sofia@alumno.mx"));

        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    private CorreoService servicio() {
        return new CorreoService(mailSender, estudianteService, reporteService,
                "sistema@correo.com", "clave", "alumno.mx");
    }

    private void fallaElEnvioCon(RuntimeException error) {
        estudianteCon("sofia@correo.com");
        prepararEnvio();
        when(reporteService.generarExpediente("2030"))
                .thenReturn(new ArchivoContenidoDTO("expediente_2030.pdf", "application/pdf", PDF));
        doThrow(error).when(mailSender).send(any(MimeMessage.class));
    }

    private void prepararEnvio() {
        when(mailSender.createMimeMessage()).thenAnswer(llamada -> new MimeMessage((Session) null));
    }

    private MimeMessage enviado() throws Exception {
        ArgumentCaptor<MimeMessage> mensaje = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(mensaje.capture());
        mensaje.getValue().saveChanges();
        return mensaje.getValue();
    }

    //Partes finales del mensaje (texto y adjuntos), sin los contenedores multipart
    private List<Part> partes(Part parte) throws Exception {
        List<Part> resultado = new ArrayList<>();
        if (parte.getContent() instanceof Multipart multiparte) {
            for (int i = 0; i < multiparte.getCount(); i++) {
                resultado.addAll(partes(multiparte.getBodyPart(i)));
            }
        } else {
            resultado.add(parte);
        }
        return resultado;
    }

    private void estudianteCon(String correo) {
        when(estudianteService.findByBoleta("2030")).thenReturn(estudiante(correo));
    }

    private EstudianteDTO estudiante(String correo) {
        EstudianteDTO estudiante = new EstudianteDTO();
        estudiante.setBoleta("2030");
        estudiante.setNombre("Sofía Ramírez Torres");
        estudiante.setCorreo(correo);
        estudiante.setProgramaAcademico("Ingeniería");
        return estudiante;
    }
}
