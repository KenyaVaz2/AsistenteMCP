package mx.ipn.agent.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;

/** Decision estructurada que devuelve el modelo en la primera llamada. */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatToolDecision {

    private boolean requiresTool;
    private String tool;
    private JsonNode arguments;
    private String response;
}
