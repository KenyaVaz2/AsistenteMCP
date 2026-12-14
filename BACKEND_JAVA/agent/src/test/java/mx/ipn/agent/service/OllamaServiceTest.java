package mx.ipn.agent.service;

import com.sun.net.httpserver.HttpServer;
import mx.ipn.agent.config.OllamaProperties;
import mx.ipn.agent.dto.OllamaMessage;
import mx.ipn.agent.exception.IntegracionException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** URL de Ollama cambiable en caliente: solo tuneles de cloudflared, y solo si Ollama responde. */
class OllamaServiceTest {

    @Test
    void aceptaYNormalizaUnTunelDeCloudflared() {
        assertThat(OllamaService.validarUrlDeTunel(" https://Mi-Tunel-123.trycloudflare.com/ "))
                .isEqualTo("https://mi-tunel-123.trycloudflare.com");
        assertThat(OllamaService.validarUrlDeTunel("https://a.b-c.trycloudflare.com:443"))
                .isEqualTo("https://a.b-c.trycloudflare.com");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "", "   ", "http://abc.trycloudflare.com", "https://trycloudflare.com",
            "https://abc.trycloudflare.com.evil.com", "https://evil.com/.trycloudflare.com",
            "https://evil.com#.trycloudflare.com", "https://abc.trycloudflare.com@evil.com",
            "https://abc.trycloudflare.com:8443", "https://abc.trycloudflare.com/api",
            "https://abc.trycloudflare.com?x=1", "http://localhost:11434", "no es una url"})
    void rechazaCualquierOtraUrl(String url) {
        assertThatThrownBy(() -> OllamaService.validarUrlDeTunel(url)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rechazaUrlNula() {
        assertThatThrownBy(() -> OllamaService.validarUrlDeTunel(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void verificaYCambiaLaUrlSoloCuandoOllamaResponde() throws Exception {
        HttpServer ollama = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        ollama.createContext("/api/tags", intercambio -> {
            byte[] cuerpo = "{\"models\":[]}".getBytes(StandardCharsets.UTF_8);
            intercambio.sendResponseHeaders(200, cuerpo.length);
            intercambio.getResponseBody().write(cuerpo);
            intercambio.close();
        });
        ollama.createContext("/api/chat", intercambio -> {
            intercambio.getRequestBody().readAllBytes();
            byte[] cuerpo = "{\"message\":{\"role\":\"assistant\",\"content\":\"desde el tunel\"},\"done\":true}"
                    .getBytes(StandardCharsets.UTF_8);
            intercambio.getResponseHeaders().add("Content-Type", "application/json");
            intercambio.sendResponseHeaders(200, cuerpo.length);
            intercambio.getResponseBody().write(cuerpo);
            intercambio.close();
        });
        ollama.start();
        try {
            OllamaProperties propiedades = new OllamaProperties();
            propiedades.setBaseUrl("http://127.0.0.1:1");
            propiedades.setModel("qwen3:8b");
            OllamaService servicio = new OllamaService(propiedades);
            String nueva = "http://127.0.0.1:" + ollama.getAddress().getPort();

            servicio.verificar(nueva);
            assertThat(servicio.getBaseUrl()).isEqualTo("http://127.0.0.1:1");
            servicio.cambiarUrl(nueva);
            assertThat(servicio.getBaseUrl()).isEqualTo(nueva);
            assertThat(servicio.getModelo()).isEqualTo("qwen3:8b");
            assertThat(servicio.chat(List.of(new OllamaMessage("user", "hola")), null)).isEqualTo("desde el tunel");
        } finally {
            ollama.stop(0);
        }
    }

    @Test
    void verificarFallaSiNadaResponde() {
        OllamaProperties propiedades = new OllamaProperties();
        propiedades.setBaseUrl("http://127.0.0.1:1");
        propiedades.setModel("qwen3:8b");
        OllamaService servicio = new OllamaService(propiedades);

        assertThatThrownBy(() -> servicio.verificar("http://127.0.0.1:1")).isInstanceOf(IntegracionException.class);
        assertThat(servicio.getBaseUrl()).isEqualTo("http://127.0.0.1:1");
    }
}
