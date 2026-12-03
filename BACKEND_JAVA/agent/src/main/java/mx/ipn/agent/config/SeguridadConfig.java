package mx.ipn.agent.config;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DefaultOAuth2AuthenticatedPrincipal;
import org.springframework.security.oauth2.server.resource.introspection.BadOpaqueTokenException;
import org.springframework.security.oauth2.server.resource.introspection.OpaqueTokenIntrospector;
import org.springframework.security.web.SecurityFilterChain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

@Configuration
public class SeguridadConfig {

    @Bean
    SecurityFilterChain seguridad(HttpSecurity http, OpaqueTokenIntrospector tokens) {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.opaqueToken(opaque -> opaque.introspector(tokens)))
                .build();
    }

    @Bean
    OpaqueTokenIntrospector tokens(@Value("${API_AUTH_TOKEN:}") String tokenApi) {
        byte[] esperado = tokenApi.strip().getBytes(StandardCharsets.UTF_8);
        return token -> {
            if (esperado.length == 0 || !MessageDigest.isEqual(esperado, token.getBytes(StandardCharsets.UTF_8))) {
                throw new BadOpaqueTokenException("Token inválido.");
            }
            return new DefaultOAuth2AuthenticatedPrincipal(Map.of("sub", "api-academica"), List.of());
        };
    }
}
