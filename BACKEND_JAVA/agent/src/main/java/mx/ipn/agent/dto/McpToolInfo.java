package mx.ipn.agent.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonPropertyOrder({"name", "description", "inputSchema"})
public class McpToolInfo {

    private String name;
    private String description;
    private Map<String, Object> inputSchema;
}
