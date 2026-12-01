package mx.ipn.agent.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonPropertyOrder({"model", "messages", "stream", "format", "think"})
public class OllamaRequest {

    private String model;
    private List<OllamaMessage> messages;
    private boolean stream;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private JsonNode format; //JSON Schema para structured output

    private boolean think;
}
