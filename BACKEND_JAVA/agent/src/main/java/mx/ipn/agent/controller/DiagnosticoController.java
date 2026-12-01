package mx.ipn.agent.controller;

import lombok.RequiredArgsConstructor;
import mx.ipn.agent.dto.McpToolInfo;
import mx.ipn.agent.service.McpService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class DiagnosticoController {

    private final McpService mcpService;

    @GetMapping("/")
    public String inicio() {
        return "Agent funcionando";
    }

    @GetMapping("/test/mcp/tools")
    public List<McpToolInfo> tools() {
        return mcpService.listTools();
    }
}
