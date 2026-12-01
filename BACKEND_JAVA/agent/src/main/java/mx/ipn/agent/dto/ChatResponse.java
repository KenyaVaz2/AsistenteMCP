package mx.ipn.agent.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonPropertyOrder({"response", "toolUsed"})
@JsonInclude(JsonInclude.Include.ALWAYS) //el frontend exige toolUsed, aunque sea null
public class ChatResponse {

    private String response;
    private String toolUsed;
}
