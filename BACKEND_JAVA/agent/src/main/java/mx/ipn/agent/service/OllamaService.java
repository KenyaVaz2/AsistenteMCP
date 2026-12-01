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

import java.net.http.HttpClient;
import java.util.List;

@Service
public class OllamaService {

    private final RestClient restClient;
    private final String modelo;

    public OllamaService(OllamaProperties propiedades) {
        JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build());
        fabrica.setReadTimeout(propiedades.getTimeout());

        this.restClient = RestClient.builder()
                .baseUrl(propiedades.getBaseUrl())
                .requestFactory(fabrica)
                .build();
        this.modelo = propiedades.getModel();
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
