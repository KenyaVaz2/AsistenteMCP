package mx.ipn.agent.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@Getter
@Setter
@ConfigurationProperties("agent.ollama")
public class OllamaProperties {

    private String baseUrl;
    private String model;
    private Duration timeout = Duration.ofSeconds(100);
}
