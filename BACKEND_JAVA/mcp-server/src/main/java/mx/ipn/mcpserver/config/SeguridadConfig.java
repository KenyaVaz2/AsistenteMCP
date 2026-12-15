package mx.ipn.mcpserver.config;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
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
    SecurityFilterChain seguridad(HttpSecurity http, OpaqueTokenIntrospector tokens,
            @Value("${spring.ai.mcp.server.streamable-http.mcp-endpoint:/mcp}") String mcpEndpoint) {
        return http
                // Las solicitudes previas (OPTIONS) de CORS se resuelven antes de pedir el token.
                .cors(Customizer.withDefaults())
                // El cliente envía el token explícitamente en Authorization en cada solicitud.
                .csrf(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                        .requestMatchers(mcpEndpoint).hasAuthority("MCP")
                        .anyRequest().hasAuthority("ACADEMICA"))
                .oauth2ResourceServer(oauth -> oauth.opaqueToken(opaque -> opaque.introspector(tokens)))
                .build();
    }

    @Bean
    OpaqueTokenIntrospector tokens(
            @Value("${API_AUTH_TOKEN:}") String tokenApi,
            @Value("${MCP_AUTH_TOKEN:}") String tokenMcp) {
        byte[] api = tokenApi.strip().getBytes(StandardCharsets.UTF_8);
        byte[] mcp = tokenMcp.strip().getBytes(StandardCharsets.UTF_8);
        if (api.length > 0 && MessageDigest.isEqual(api, mcp)) {
            throw new IllegalStateException("API_AUTH_TOKEN y MCP_AUTH_TOKEN deben ser distintos.");
        }

        return token -> {
            byte[] recibido = token.getBytes(StandardCharsets.UTF_8);
            if (api.length > 0 && MessageDigest.isEqual(api, recibido)) {
                return principal("api-academica", "ACADEMICA");
            }
            if (mcp.length > 0 && MessageDigest.isEqual(mcp, recibido)) {
                return principal("agente-mcp", "MCP");
            }
            throw new BadOpaqueTokenException("Token inválido.");
        };
    }

    private DefaultOAuth2AuthenticatedPrincipal principal(String nombre, String permiso) {
        return new DefaultOAuth2AuthenticatedPrincipal(nombre, Map.of("sub", nombre),
                List.of(new SimpleGrantedAuthority(permiso)));
    }
}
