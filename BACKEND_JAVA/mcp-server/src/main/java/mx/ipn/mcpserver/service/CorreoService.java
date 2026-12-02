package mx.ipn.mcpserver.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import mx.ipn.mcpserver.dto.ArchivoContenidoDTO;
import mx.ipn.mcpserver.dto.EnvioCorreoDTO;
import mx.ipn.mcpserver.dto.EstudianteDTO;
import mx.ipn.mcpserver.exception.CorreoException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Correos al estudiante: el expediente en PDF y la bienvenida. No guarda nada en las bases. */
@Slf4j
@Service
public class CorreoService {

    static final String ASUNTO_EXPEDIENTE = "Tu expediente académico — AsistenteMCP";
    static final String ASUNTO_BIENVENIDA = "Bienvenido a AsistenteMCP";

    private static final String TEXTO_EXPEDIENTE = """
            Hola, %s:

            Adjuntamos tu expediente académico solicitado.

            Saludos, equipo AsistenteMCP.
            """;

    private static final String TEXTO_BIENVENIDA = """
            Hola, %s:

            Tu registro en AsistenteMCP se realizó correctamente.

            Boleta: %s
            Programa académico: %s

            Saludos, equipo AsistenteMCP.
            """;

    private final JavaMailSender mailSender;
    private final EstudianteService estudianteService;
    private final ReporteService reporteService;
    private final String remitente;
    private final String clave;
    private final List<String> dominiosBloqueados;

    public CorreoService(JavaMailSender mailSender,
                         EstudianteService estudianteService,
                         ReporteService reporteService,
                         @Value("${spring.mail.username:}") String remitente,
                         @Value("${spring.mail.password:}") String clave,
                         @Value("${correo.dominios-bloqueados:}") String dominiosBloqueados) {
        this.mailSender = mailSender;
        this.estudianteService = estudianteService;
        this.reporteService = reporteService;
        this.remitente = remitente.strip();
        this.clave = clave.strip();
        this.dominiosBloqueados = Arrays.stream(dominiosBloqueados.split(","))
                .map(dominio -> dominio.strip().toLowerCase(Locale.ROOT))
                .filter(dominio -> !dominio.isEmpty())
                .toList();
    }

    /** Genera el expediente y lo envia como adjunto al correo registrado del estudiante. */
    public EnvioCorreoDTO enviarExpediente(String boleta) {
        EstudianteDTO estudiante = estudianteService.findByBoleta(boleta.strip());
        String destinatario = validarDestinatario(estudiante.getCorreo());
        verificarConfiguracion();

        ArchivoContenidoDTO pdf = reporteService.generarExpediente(estudiante.getBoleta());
        enviar(destinatario, ASUNTO_EXPEDIENTE,
                TEXTO_EXPEDIENTE.formatted(primerNombre(estudiante)), pdf);

        return new EnvioCorreoDTO(estudiante.getBoleta(), destinatario, ASUNTO_EXPEDIENTE, pdf.getNombre(),
                "El expediente se envió a " + destinatario);
    }

    /** Nunca lanza excepciones: un fallo del correo no debe afectar un registro ya realizado. */
    public void enviarBienvenida(EstudianteDTO estudiante) {
        try {
            String destinatario = validarDestinatario(estudiante.getCorreo());
            verificarConfiguracion();
            enviar(destinatario, ASUNTO_BIENVENIDA, TEXTO_BIENVENIDA.formatted(
                    primerNombre(estudiante), estudiante.getBoleta(), estudiante.getProgramaAcademico()), null);
            log.info("Correo de bienvenida enviado al estudiante {}", estudiante.getBoleta());
        } catch (RuntimeException ex) {
            log.warn("No se envió el correo de bienvenida al estudiante {}: {}",
                    estudiante.getBoleta(), ex.getMessage());
        }
    }

    private void enviar(String destinatario, String asunto, String texto, ArchivoContenidoDTO adjunto) {
        try {
            MimeMessage mensaje = mailSender.createMimeMessage();
            MimeMessageHelper ayudante =
                    new MimeMessageHelper(mensaje, adjunto != null, StandardCharsets.UTF_8.name());
            ayudante.setFrom(remitente);
            ayudante.setTo(destinatario);
            ayudante.setSubject(asunto);
            ayudante.setText(texto);
            if (adjunto != null) {
                ayudante.addAttachment(adjunto.getNombre(),
                        new ByteArrayResource(adjunto.getContenido()), adjunto.getTipoMime());
            }
            mailSender.send(mensaje);
        } catch (MailAuthenticationException ex) {
            log.warn("El servidor de correo rechazó la autenticación: {}", ex.getMessage());
            throw new CorreoException(HttpStatus.BAD_GATEWAY, "CORREO_AUTENTICACION",
                    "El servidor de correo rechazó las credenciales. Revisa el usuario y la contraseña de aplicación.",
                    ex);
        } catch (MailException | MessagingException ex) {
            log.warn("Falló el envío de correo: {}", ex.getMessage());
            throw new CorreoException(HttpStatus.BAD_GATEWAY, "CORREO_NO_ENVIADO",
                    "No fue posible enviar el correo. Revisa la conexión e inténtalo de nuevo.", ex);
        }
    }

    private String validarDestinatario(String correo) {
        String direccion = correo == null ? "" : correo.strip();
        try {
            new InternetAddress(direccion, true).validate();
        } catch (AddressException ex) {
            throw destinatarioInvalido("El estudiante no tiene un correo válido.");
        }
        String dominio = direccion.substring(direccion.lastIndexOf('@') + 1).toLowerCase(Locale.ROOT);
        if (dominiosBloqueados.contains(dominio)) {
            throw destinatarioInvalido("El correo del estudiante usa el dominio de ejemplo " + dominio
                    + ". Actualízalo con una dirección real antes de enviar.");
        }
        return direccion;
    }

    private CorreoException destinatarioInvalido(String mensaje) {
        return new CorreoException(HttpStatus.BAD_REQUEST, "CORREO_DESTINATARIO_INVALIDO", mensaje);
    }

    private void verificarConfiguracion() {
        if (remitente.isEmpty() || clave.isEmpty()) {
            throw new CorreoException(HttpStatus.SERVICE_UNAVAILABLE, "CORREO_NO_CONFIGURADO",
                    "El envío de correo no está configurado en el servidor.");
        }
    }

    private String primerNombre(EstudianteDTO estudiante) {
        return estudiante.getNombre().strip().split("\\s+")[0];
    }
}
