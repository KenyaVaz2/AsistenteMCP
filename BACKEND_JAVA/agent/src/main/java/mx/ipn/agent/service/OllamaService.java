package mx.ipn.agent.service;

import mx.ipn.agent.config.OllamaProperties;
import mx.ipn.agent.dto.OllamaMessage;
import mx.ipn.agent.dto.OllamaRequest;
import mx.ipn.agent.dto.OllamaResponse;
import mx.ipn.agent.exception.IntegracionException;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class OllamaService {

    private static final Pattern HOST_TUNEL = Pattern.compile("[a-z0-9-]+(\\.[a-z0-9-]+)*\\.trycloudflare\\.com");

    private final Duration timeout;
    private final String modelo;
    // La URL puede cambiar mientras el agent corre (cada sesion de Colab genera un tunel nuevo).
    private volatile String baseUrl;
    private volatile RestClient restClient;

    public OllamaService(OllamaProperties propiedades) {
        this.timeout = propiedades.getTimeout();
        this.modelo = propiedades.getModel();
        cambiarUrl(propiedades.getBaseUrl());
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getModelo() {
        return modelo;
    }

    /** Usa la nueva URL en las llamadas siguientes (solo en memoria: al reiniciar vuelve a la configurada). */
    public void cambiarUrl(String url) {
        this.restClient = crearCliente(url, timeout);
        this.baseUrl = url;
    }

    /**
     * Solo se acepta un tunel de cloudflared (https://algo.trycloudflare.com): quien tenga el token
     * no puede dirigir el texto del chat a un servidor cualquiera. Devuelve la URL normalizada.
     */
    public static String validarUrlDeTunel(String url) {
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("Falta la URL.");
        }
        URI uri;
        try {
            uri = new URI(url.strip());
        } catch (URISyntaxException ex) {
            throw new IllegalArgumentException("La URL no es valida.");
        }
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        boolean valida = "https".equalsIgnoreCase(uri.getScheme()) && HOST_TUNEL.matcher(host).matches()
                && uri.getUserInfo() == null && (uri.getPort() == -1 || uri.getPort() == 443)
                && (uri.getPath() == null || uri.getPath().isEmpty() || "/".equals(uri.getPath()))
                && uri.getQuery() == null && uri.getFragment() == null;
        if (!valida) {
            throw new IllegalArgumentException("Solo se acepta una URL https://<nombre>.trycloudflare.com");
        }
        return "https://" + host;
    }

    /** Comprueba que Ollama responda en esa URL (GET /api/tags, maximo 10 s) sin cambiar la actual. */
    public void verificar(String url) {
        try {
            crearCliente(url, Duration.ofSeconds(10)).get().uri("/api/tags").retrieve().toBodilessEntity();
        } catch (RestClientException ex) {
            throw new IntegracionException("Ollama no respondio en la URL indicada.", ex);
        }
    }

    private static RestClient crearCliente(String url, Duration tiempoMaximo) {
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
                        .connectTimeout(Duration.ofSeconds(10)).build());
        fabrica.setReadTimeout(tiempoMaximo);
        return RestClient.builder().baseUrl(url).requestFactory(fabrica).build();
    }

    /** Llamada a /api/chat sin streaming. format es opcional (structured output). */
    public String chat(List<OllamaMessage> mensajes, JsonNode format) {
        OllamaRequest solicitud = new OllamaRequest(modelo, mensajes, false, format, false);
        OllamaResponse respuesta;
        try {
            respuesta = restClient.post()
                    .uri("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(solicitud)
                    .retrieve()
                    .body(OllamaResponse.class);
        } catch (RestClientException ex) {
            throw new IntegracionException("No fue posible consultar a Ollama.", ex);
        }

        if (respuesta == null || respuesta.getMessage() == null
                || respuesta.getMessage().getContent() == null
                || respuesta.getMessage().getContent().isBlank()) {
            throw new IntegracionException("Ollama devolvió una respuesta vacía.");
        }
        return respuesta.getMessage().getContent();
    }
}
