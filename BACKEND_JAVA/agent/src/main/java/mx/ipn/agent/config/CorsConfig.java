package mx.ipn.agent.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * CORS para el frontend (Vite en desarrollo o Netlify en la nube). Los orígenes se indican en
 * CORS_ALLOWED_ORIGINS, separados por comas y sin barra final.
 *
 * <p>Se registra como fuente para Spring Security (no con WebMvcConfigurer) para que también
 * lleven las cabeceras las respuestas 401 y las solicitudes previas (OPTIONS) sin token.
 */
@Configuration
public class CorsConfig {

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${agent.cors.allowed-origins}") String[] origenesPermitidos) {
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(origenesPermitidos));
        config.setAllowedMethods(List.of("GET", "POST"));
        config.setAllowedHeaders(List.of("Content-Type", "Authorization"));
        fuente.registerCorsConfiguration("/**", config);
        return fuente;
    }
}
