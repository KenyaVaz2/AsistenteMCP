package mx.ipn.agent.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;
import java.time.Duration;

@Getter
@Setter
@ConfigurationProperties("agent.mcp")
public class McpProperties {

    private URI serverUrl;
    private String token = "";
    private Duration timeout = Duration.ofSeconds(100);
}
