package mx.ipn.mcpserver.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** CORS: sin origenes configurados no se permite nada; con origenes, solo esos. */
class CorsConfigTest {

    private final CorsConfig configuracion = new CorsConfig();

    @Test
    void sinOrigenesNoPermiteNinguno() {
        CorsConfigurationSource fuente = configuracion.corsConfigurationSource(new String[0]);
        assertNull(fuente.getCorsConfiguration(new MockHttpServletRequest("GET", "/estudiantes")));
    }

    @Test
    void conOrigenesPermiteSoloEsos() {
        CorsConfigurationSource fuente = configuracion
                .corsConfigurationSource(new String[] {"https://mi-app.netlify.app"});

        CorsConfiguration config = fuente.getCorsConfiguration(new MockHttpServletRequest("GET", "/estudiantes"));
        assertEquals(List.of("https://mi-app.netlify.app"), config.getAllowedOrigins());
        assertEquals(List.of("GET", "POST", "PUT", "PATCH", "DELETE"), config.getAllowedMethods());
        assertEquals(List.of("Content-Type", "Authorization"), config.getAllowedHeaders());
        assertEquals(List.of("Content-Disposition"), config.getExposedHeaders());
    }
}
