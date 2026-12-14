package mx.ipn.mcpserver.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * CORS para un frontend publicado en otro dominio (por ejemplo, Netlify). Los orígenes se indican
 * en la variable CORS_ALLOWED_ORIGINS, separados por comas y sin barra final. Si está vacía no se
 * permite ningún origen externo (comportamiento anterior: el front usa un proxy del mismo origen).
 * La protección de los datos sigue siendo el token Bearer; CORS solo limita qué páginas web
 * pueden leer las respuestas desde el navegador.
 *
 * <p>Se registra como fuente para Spring Security (no con WebMvcConfigurer) para que también
 * lleven las cabeceras las respuestas 401 y las solicitudes previas (OPTIONS) sin token.
 */
@Configuration
public class CorsConfig {

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${api.cors.allowed-origins:}") String[] origenesPermitidos) {
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        if (origenesPermitidos.length == 0) {
            return fuente;
        }
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(origenesPermitidos));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        config.setAllowedHeaders(List.of("Content-Type", "Authorization"));
        config.setExposedHeaders(List.of("Content-Disposition"));
        config.setMaxAge(3600L);
        fuente.registerCorsConfiguration("/**", config);
        return fuente;
    }
}
