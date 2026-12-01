package mx.ipn.agent.service;

import mx.ipn.agent.dto.ChatRequest;
import mx.ipn.agent.dto.ChatResponse;
import mx.ipn.agent.dto.McpToolInfo;
import mx.ipn.agent.exception.IntegracionException;
import mx.ipn.agent.validation.ArgumentSchemaMatcher;
import mx.ipn.agent.validation.ChatDecisionSchema;
import mx.ipn.agent.validation.ToolArgumentValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.net.http.HttpTimeoutException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    private static final McpToolInfo HISTORIAL = tool("consultar_historial", "estudianteId", "integer");
    private static final McpToolInfo ESTUDIANTE = tool("consultar_estudiante", "boleta", "string");
    private static final McpToolInfo ELIMINAR = tool("eliminar_estudiante", "boleta", "string");

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Mock
    private McpService mcpService;
    @Mock
    private OllamaService ollamaService;

    private ChatService chatService;

    @BeforeEach
    void crearServicio() {
        ChatDecisionSchema esquema = new ChatDecisionSchema(jsonMapper);
        ToolArgumentValidator validador = new ToolArgumentValidator(new ArgumentSchemaMatcher(), jsonMapper);
        chatService = new ChatService(mcpService, ollamaService, esquema, validador, jsonMapper);
        lenient().when(mcpService.listTools()).thenReturn(List.of(HISTORIAL, ESTUDIANTE, ELIMINAR));
    }

    @Test
    void ejecutaLaToolConservandoTiposYRedactaLaRespuesta() {
        decide("consultar_historial", "{\"estudianteId\":3}");
        when(ollamaService.chat(anyList(), isNull())).thenReturn("Listo");
        when(mcpService.callTool("consultar_historial", Map.of("estudianteId", 3))).thenReturn("{}");

        ChatResponse respuesta = chat("Historial del estudiante 3");

        assertThat(respuesta).isEqualTo(new ChatResponse("Listo", "consultar_historial"));
    }

    @Test
    void conservaLosCerosIniciales() {
        decide("consultar_estudiante", "{\"boleta\":\"00003\"}");
        when(ollamaService.chat(anyList(), isNull())).thenReturn("Listo");
        when(mcpService.callTool("consultar_estudiante", Map.of("boleta", "00003"))).thenReturn("");

        assertThat(chat("Consulta boleta 00003").getToolUsed()).isEqualTo("consultar_estudiante");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}", "{\"estudianteId\":null}", "{\"estudianteId\":\"3\"}", "{\"estudianteId\":3.5}",
            "{\"estudianteId\":3,\"extra\":1}", "{\"EstudianteId\":3}",
            "{\"estudianteId\":3,\"estudianteId\":4}"})
    void bloqueaArgumentosInvalidos(String argumentos) {
        decide("consultar_historial", argumentos);

        assertThat(chat("Historial del estudiante 3").getToolUsed()).isNull();
        verify(mcpService, never()).callTool(any(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "no es json", "{}", "[]",
            "{\"requiresTool\":true,\"tool\":\"otra\",\"arguments\":{},\"response\":null}",
            "{\"requiresTool\":false,\"tool\":null,\"arguments\":{},\"response\":null}"})
    void controlaDecisionesMalFormadas(String decision) {
        when(ollamaService.chat(anyList(), any(ObjectNode.class))).thenReturn(decision);

        ChatResponse respuesta = chat("Consulta datos");

        assertThat(respuesta.getToolUsed()).isNull();
        assertThat(respuesta.getResponse()).startsWith("No pude interpretar");
        verify(mcpService, never()).callTool(any(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Elimina al estudiante", "Elimina al estudiante 20250000031", "Periodo 2025000003-1"})
    void noEscribeConUnaBoletaQueElUsuarioNoProporciono(String mensaje) {
        decide("eliminar_estudiante", "{\"boleta\":\"2025000003\"}");

        ChatResponse respuesta = chat(mensaje);

        assertThat(respuesta.getResponse()).contains("Indica explícitamente el dato boleta");
        verify(mcpService, never()).callTool(any(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Consulta el historial", "Historial de la boleta 2025000003", "Historial periodo 2026-3"})
    void noConsultaConUnIdInternoQueElUsuarioNoProporciono(String mensaje) {
        decide("consultar_historial", "{\"estudianteId\":3}");

        assertThat(chat(mensaje).getResponse()).contains("Indica explícitamente el dato estudianteId");
        verify(mcpService, never()).callTool(any(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Evaluaciones del estudiante 3", "Evaluaciones del estudiante 3 del periodo actual"})
    void noDeduceElPeriodo(String mensaje) {
        decideEvaluaciones();

        assertThat(chat(mensaje).getResponse()).contains("Indica explícitamente el dato periodo");
        verify(mcpService, never()).callTool(any(), any());
    }

    @Test
    void aceptaElPeriodoExpresadoEnLenguajeNatural() {
        decideEvaluaciones();
        when(ollamaService.chat(anyList(), isNull())).thenReturn("Listo");
        when(mcpService.callTool(eq("consultar_evaluaciones"), any())).thenReturn("[]");

        assertThat(chat("Evaluaciones del estudiante 3, segundo semestre de 2026").getToolUsed())
                .isEqualTo("consultar_evaluaciones");
    }

    private void decideEvaluaciones() {
        when(mcpService.listTools()).thenReturn(List.of(new McpToolInfo("consultar_evaluaciones", "e", Map.of(
                "type", "object",
                "properties", Map.of(
                        "estudianteId", Map.of("type", "integer"),
                        "periodo", Map.of("type", "string")),
                "required", List.of("estudianteId", "periodo")))));
        decide("consultar_evaluaciones", "{\"estudianteId\":3,\"periodo\":\"2026-2\"}");
    }

    @Test
    void escribeCuandoElUsuarioProporcionaLaBoleta() {
        decide("eliminar_estudiante", "{\"boleta\":\"2025000003\"}");
        when(ollamaService.chat(anyList(), isNull())).thenReturn("Listo");
        when(mcpService.callTool(eq("eliminar_estudiante"), any())).thenReturn("{}");

        assertThat(chat("Elimina la boleta 2025000003.").getToolUsed()).isEqualTo("eliminar_estudiante");
    }

    @Test
    void errorDeLaToolNoReportaToolUsadaNiDetalles() {
        decide("consultar_historial", "{\"estudianteId\":3}");
        when(mcpService.callTool(any(), any())).thenThrow(new IntegracionException("secreto"));

        ChatResponse respuesta = chat("Historial 3");

        assertThat(respuesta.getToolUsed()).isNull();
        assertThat(respuesta.getResponse()).doesNotContain("secreto").startsWith("No pude completar");
    }

    @Test
    void falloAlRedactarConservaLaToolEjecutada() {
        decide("consultar_historial", "{\"estudianteId\":3}");
        when(mcpService.callTool(any(), any())).thenReturn("{}");
        when(ollamaService.chat(anyList(), isNull())).thenThrow(
                new IntegracionException("x", new HttpTimeoutException("timeout")));

        ChatResponse respuesta = chat("Historial 3");

        assertThat(respuesta).isEqualTo(new ChatResponse(
                "La consulta superó el tiempo de espera. Inténtalo de nuevo.", "consultar_historial"));
    }

    @Test
    void mensajeEnBlancoNoLlamaAServicios() {
        assertThat(chat("  ").getToolUsed()).isNull();
        verifyNoInteractions(ollamaService);
        verify(mcpService, never()).listTools();
    }

    @Test
    void elEsquemaDeDecisionNoModificaElInputSchema() {
        ObjectNode esquema = new ChatDecisionSchema(jsonMapper).crear(List.of(HISTORIAL, ESTUDIANTE));

        assertThat(esquema.get("anyOf")).hasSize(3);
        assertThat(esquema.at("/anyOf/0/properties/arguments/additionalProperties").booleanValue()).isFalse();
        assertThat(HISTORIAL.getInputSchema()).doesNotContainKey("additionalProperties");
    }

    private ChatResponse chat(String mensaje) {
        return chatService.chat(new ChatRequest(mensaje));
    }

    private void decide(String tool, String argumentos) {
        when(ollamaService.chat(anyList(), any(ObjectNode.class))).thenReturn(
                "{\"requiresTool\":true,\"tool\":\"" + tool + "\",\"arguments\":" + argumentos
                        + ",\"response\":null}");
    }

    private static McpToolInfo tool(String nombre, String argumento, String tipo) {
        return new McpToolInfo(nombre, nombre, Map.of(
                "type", "object",
                "properties", Map.of(argumento, Map.of("type", tipo, "description", argumento)),
                "required", List.of(argumento)));
    }
}
